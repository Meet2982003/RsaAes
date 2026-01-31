// api/apiClient.js
"use client";

import {
  fetchAndImportServerPublicKey,
  ensureClientKeysSecure,
  hybridEncryptForServer,
  hybridDecryptFromServer,
} from "../lib/crypto";
import appConfig from "../config/appConfig";

/**
 * Unified POST helper for encrypted API communication.
 * Handles:
 *  - JWKS fetch & server public key import
 *  - Secure client RSA keypair in IndexedDB
 *  - Hybrid AES-GCM + RSA-OAEP encryption/decryption
 */
export async function postJson(urlPath, payload) {
  console.log("🚀 [postJson] Starting request:", urlPath);

  // ✅ 1. Fetch server public key (from JWKS)
  let serverPubKey;
  try {
    serverPubKey = await fetchAndImportServerPublicKey();
    console.log("✅ Server public key loaded:", serverPubKey);
  } catch (err) {
    console.error("❌ Failed to fetch server public key (JWKS):", err);
    throw err;
  }

  // ✅ 2. Ensure secure client RSA keypair
  const clientKeys = await ensureClientKeysSecure();
  console.log("🔑 Client keys loaded:", clientKeys);

  const clientPublicKeyB64 = clientKeys.publicKeyB64;
  const clientPrivateKey = clientKeys.privateKey;

  // ✅ 3. Encrypt request payload if encryption is enabled
  let bodyToSend = payload;
  if (appConfig.encryptionEnabled) {
    try {
      console.log("Payload before encryption:", payload);
      bodyToSend = await hybridEncryptForServer(
        payload,
        serverPubKey,
        clientPublicKeyB64
      );
      console.log("Encrypted payload:", bodyToSend);
    } catch (err) {
      console.error("❌ Encryption failed:", err);
      throw err;
    }
  }

  // ✅ 4. Send to backend
  const fullUrl = `${appConfig.backendBaseUrl}${urlPath}`;
  console.log("📡 Sending POST to:", fullUrl);

  const resp = await fetch(fullUrl, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(bodyToSend),
  });

  if (!resp.ok) {
    console.error("❌ Server error:", resp.status, resp.statusText);
    throw new Error(`Request failed: ${resp.status}`);
  }

  // ✅ 5. Parse and decrypt if needed
  const json = await resp.json();
  console.log("📨 Response received:", json);

  if (!appConfig.encryptionEnabled) return json;

  if (json && json.encryptedKey && json.iv && json.cipherText) {
    try {
      const decrypted = await hybridDecryptFromServer(json, clientPrivateKey);
      console.log("🔓 Decrypted response:", decrypted);
      return decrypted;
    } catch (err) {
      console.error("❌ Decryption failed:", err);
      throw err;
    }
  }

  console.log("➡️ Returning unencrypted response.");
  return json;
}

export const postEncrypted = postJson;
