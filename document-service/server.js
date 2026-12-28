
const http = require("http");
const db = require("./db");
const fs = require("fs");
const path = require("path");
const crypto = require("crypto");

const PORT = 8084;
const uploadDir = path.join(__dirname, "uploads");
const MAX_FILE_SIZE = 10 * 1024 * 1024;
const allowedTypes = ["image/jpeg", "image/png", "image/webp"];

if (!fs.existsSync(uploadDir)) {
    fs.mkdirSync(uploadDir, { recursive: true });
}

function sendJson(res, status, data) {
    res.writeHead(status, { "Content-Type": "application/json" });
    res.end(JSON.stringify(data));
}

function getFileName(originalName) {
    return decodeURIComponent(originalName)
        .replace(/\\/g, "/")
        .split("/")
        .pop()
        .replace(/[^a-zA-Z0-9._-]/g, "_");
}

function receiveImage(req, callback) {
    const chunks = [];
    let totalSize = 0;
    let tooLarge = false;

    req.on("data", (chunk) => {
        totalSize += chunk.length;

        if (totalSize > MAX_FILE_SIZE) {
            tooLarge = true;
        }
        else {
            chunks.push(chunk);
        }
    });

    req.on("end", () => {
        if (tooLarge) {
            return callback("large");
        }

        if (totalSize === 0) {
            return callback("empty");
        }

        callback(null, Buffer.concat(chunks));
    });
}

function handleUploadError(res, error) {
    if (!error) {
        return false;
    }

    sendJson(res, error === "large" ? 413 : 400, {
        message: error === "large"
            ? "Image exceeds the 10 MB limit"
            : "Image file is empty"
    });

    return true;
}

function saveFile(filePath, fileBuffer, callback) {
    fs.writeFile(filePath, fileBuffer, callback);
}

const server = http.createServer((req, res) => {
    res.setHeader("Access-Control-Allow-Origin", "http://localhost:5173");
    res.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
    res.setHeader("Access-Control-Allow-Headers", "Content-Type, X-File-Name");

    if (req.method === "OPTIONS") {
        res.writeHead(204);
        return res.end();
    }

    const url = new URL(req.url, "http://localhost");

    if (req.method === "GET" && url.pathname === "/api/documents/health") {
        return sendJson(res, 200, {
            service: "Document Service",
            status: "running"
        });
    }

    const patientMatch = url.pathname.match(/^\/api\/patients\/(\d+)\/documents$/);

    if (req.method === "GET" && patientMatch) {
        const patientId = Number(patientMatch[1]);

        db.query(
            `SELECT id, patient_id, encounter_id, file_name, content_type,
                    uploaded_by_user_id, uploaded_at, original_document_id
             FROM documents
             WHERE patient_id = ?
             ORDER BY uploaded_at DESC`,
            [patientId],
            (error, results) => {
                if (error) {
                    console.error(error);
                    return sendJson(res, 500, {
                        message: "Could not retrieve patient documents"
                    });
                }

                sendJson(res, 200, results);
            }
        );

        return;
    }

    const documentMatch = url.pathname.match(/^\/api\/documents\/(\d+)$/);

    if (req.method === "GET" && documentMatch) {
        const documentId = Number(documentMatch[1]);

        db.query("SELECT * FROM documents WHERE id = ?", [documentId], (error, results) => {
            if (error) {
                console.error(error);
                return sendJson(res, 500, {
                    message: "Could not retrieve document information"
                });
            }

            if (results.length === 0) {
                return sendJson(res, 404, {
                    message: "Document not found"
                });
            }

            const document = results[0];
            const filePath = path.join(uploadDir, document.storage_path);

            fs.readFile(filePath, (fileError, fileBuffer) => {
                if (fileError) {
                    return sendJson(res, 404, {
                        message: "Document file not found"
                    });
                }

                res.writeHead(200, {
                    "Content-Type": document.content_type,
                    "Content-Length": fileBuffer.length,
                    "Content-Disposition": `inline; filename="${document.file_name}"`
                });

                res.end(fileBuffer);
            });
        });

        return;
    }

    const editMatch = url.pathname.match(/^\/api\/documents\/(\d+)\/edited$/);

    if (req.method === "POST" && editMatch) {
        const originalDocumentId = Number(editMatch[1]);
        const uploadedByUserId = Number(url.searchParams.get("uploadedByUserId"));
        const contentType = req.headers["content-type"];
        const originalName = req.headers["x-file-name"];

        if (!Number.isInteger(uploadedByUserId) || uploadedByUserId <= 0) {
            return sendJson(res, 400, {
                message: "A valid uploadedByUserId is required"
            });
        }

        if (!allowedTypes.includes(contentType)) {
            return sendJson(res, 400, {
                message: "Only JPEG, PNG and WebP images are supported"
            });
        }

        if (!originalName) {
            return sendJson(res, 400, {
                message: "X-File-Name header is required"
            });
        }

        const fileName = getFileName(originalName);

        db.query("SELECT * FROM documents WHERE id = ?", [originalDocumentId], (error, results) => {
            if (error) {
                console.error(error);
                return sendJson(res, 500, {
                    message: "Could not retrieve original document"
                });
            }

            if (results.length === 0) {
                return sendJson(res, 404, {
                    message: "Original document not found"
                });
            }

            const original = results[0];

            receiveImage(req, (receiveError, fileBuffer) => {
                if (handleUploadError(res, receiveError)) {
                    return;
                }

                const storedName = `${crypto.randomUUID()}${path.extname(fileName)}`;
                const filePath = path.join(uploadDir, storedName);

                saveFile(filePath, fileBuffer, (fileError) => {
                    if (fileError) {
                        console.error(fileError);
                        return sendJson(res, 500, {
                            message: "Could not save edited image"
                        });
                    }

                    const sql = `
                        INSERT INTO documents
                        (patient_id, encounter_id, file_name, content_type,
                         storage_path, uploaded_by_user_id, original_document_id)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                    `;

                    db.query(sql, [
                        original.patient_id,
                        original.encounter_id,
                        fileName,
                        contentType,
                        storedName,
                        uploadedByUserId,
                        originalDocumentId
                    ], (insertError, result) => {
                        if (insertError) {
                            fs.unlink(filePath, () => {});
                            console.error(insertError);
                            return sendJson(res, 500, {
                                message: "Could not save edited document information"
                            });
                        }

                        sendJson(res, 201, {
                            message: "Edited image saved successfully",
                            documentId: result.insertId,
                            originalDocumentId,
                            patientId: original.patient_id,
                            fileName
                        });
                    });
                });
            });
        });

        return;
    }

    if (req.method === "POST" && url.pathname === "/api/documents") {
        const patientId = Number(url.searchParams.get("patientId"));
        const encounterValue = url.searchParams.get("encounterId");
        const encounterId = encounterValue ? Number(encounterValue) : null;
        const uploadedByUserId = Number(url.searchParams.get("uploadedByUserId"));

        if (
            !Number.isInteger(patientId) || patientId <= 0 ||
            !Number.isInteger(uploadedByUserId) || uploadedByUserId <= 0 ||
            (encounterId !== null && (!Number.isInteger(encounterId) || encounterId <= 0))
        ) {
            return sendJson(res, 400, {
                message: "Valid patientId and uploadedByUserId are required, encounterId is optional"
            });
        }

        const contentType = req.headers["content-type"];
        const originalName = req.headers["x-file-name"];

        if (!allowedTypes.includes(contentType)) {
            return sendJson(res, 400, {
                message: "Only JPEG, PNG and WebP images are supported"
            });
        }

        if (!originalName) {
            return sendJson(res, 400, {
                message: "X-File-Name header is required"
            });
        }

        const fileName = getFileName(originalName);
        const storedName = `${crypto.randomUUID()}${path.extname(fileName)}`;
        const filePath = path.join(uploadDir, storedName);

        receiveImage(req, (receiveError, fileBuffer) => {
            if (handleUploadError(res, receiveError)) {
                return;
            }

            saveFile(filePath, fileBuffer, (fileError) => {
                if (fileError) {
                    console.error(fileError);
                    return sendJson(res, 500, {
                        message: "Could not save image"
                    });
                }

                const sql = `
                    INSERT INTO documents
                    (patient_id, encounter_id, file_name, content_type,
                     storage_path, uploaded_by_user_id)
                    VALUES (?, ?, ?, ?, ?, ?)
                `;

                db.query(sql, [
                    patientId,
                    encounterId,
                    fileName,
                    contentType,
                    storedName,
                    uploadedByUserId
                ], (dbError, result) => {
                    if (dbError) {
                        fs.unlink(filePath, () => {});
                        console.error(dbError);
                        return sendJson(res, 500, {
                            message: "Could not save document information"
                        });
                    }

                    sendJson(res, 201, {
                        message: "Image uploaded successfully",
                        documentId: result.insertId,
                        patientId,
                        encounterId,
                        fileName
                    });
                });
            });
        });

        return;
    }

    sendJson(res, 404, {
        message: "Endpoint not found"
    });
});

server.listen(PORT, () => {
    console.log(`Document Service running on port ${PORT}`);
});
