// crypto/crypto.js
// Secure Hybrid RSA-OAEP (server public) + AES-GCM (payload) implementation
// Uses IndexedDB for storing exported key bytes (base64). Imports into CryptoKey on load.

import appConfig from "../config/appConfig";

const enc = new TextEncoder();
const dec = new TextDecoder();

/* -------------------- Utility helpers -------------------- */
function bufToBase64(buf) {
  return btoa(String.fromCharCode(...new Uint8Array(buf)));
}
function base64ToBuf(b64) {
  const str = atob(b64);
  const arr = new Uint8Array(str.length);
  for (let i = 0; i < str.length; i++) arr[i] = str.charCodeAt(i);
  return arr.buffer;
}

/* -------------------- IndexedDB Helpers -------------------- */
function openKeyDB() {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open("secure-client-keys", 1);
    req.onupgradeneeded = (ev) => {
      const db = ev.target.result;
      if (!db.objectStoreNames.contains("keys")) db.createObjectStore("keys");
    };
    req.onsuccess = (ev) => resolve(ev.target.result);
    req.onerror = (ev) => reject(ev.target.error);
  });
}

async function idbPut(name, val) {
  const db = await openKeyDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction("keys", "readwrite");
    const store = tx.objectStore("keys");
    const req = store.put(val, name);
    req.onsuccess = () => resolve();
    req.onerror = (ev) => reject(ev.target.error);
  });
}

async function idbGet(name) {
  const db = await openKeyDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction("keys", "readonly");
    const store = tx.objectStore("keys");
    const req = store.get(name);
    req.onsuccess = (ev) => resolve(ev.target.result);
    req.onerror = (ev) => reject(ev.target.error);
  });
}

/* -------------------- Fetch server public key (JWKS) -------------------- */
/**
 * Fetches JWKS and imports first RSA key as a CryptoKey usable for RSA-OAEP wrap/encrypt.
 * Expects a JWKS at `${backendBaseUrl}/.well-known/jwks.json`.
 */
/* ---------- Fetch and Import Server Public Key ---------- */
export async function fetchAndImportServerPublicKey(
  jwksUrl = `${appConfig.backendBaseUrl}/.well-known/jwks.json`
) {
  console.log("📡 Fetching JWKS from:", jwksUrl);

  const res = await fetch(jwksUrl);
  if (!res.ok) throw new Error(`Failed to fetch JWKS: ${res.status}`);

  const jwks = await res.json();
  if (!jwks.keys || jwks.keys.length === 0) {
    throw new Error("No keys found in JWKS");
  }

  const jwk = jwks.keys[0];

  // Ensure it has necessary fields
  if (!jwk.kty || !jwk.n || !jwk.e) {
    throw new Error("Invalid JWK format from server");
  }

  console.log("🔑 Importing server public key...");

  const serverPublicKey = await crypto.subtle.importKey(
    "jwk",
    {
      kty: jwk.kty,
      n: jwk.n,
      e: jwk.e,
      alg: "RSA-OAEP-256",
      ext: true,
      key_ops: ["encrypt", "wrapKey"],
    },
    { name: "RSA-OAEP", hash: "SHA-256" },
    true,
    ["encrypt", "wrapKey"]
  );

  if (!(serverPublicKey instanceof CryptoKey)) {
    throw new Error("Server key import failed: Not a CryptoKey");
  }

  console.log("✅ Server RSA key imported successfully");
  return serverPublicKey;
}

/* -------------------- Client keypair generation & secure storage -------------------- */
/**
 * Generate client RSA-OAEP keypair, export bytes, store exported bytes (base64) in IndexedDB,
 * and return publicKey base64 + imported CryptoKey objects for immediate use.
 *
 * Private key is stored as exported pkcs8 base64, but we import it as non-extractable CryptoKey
 * when loading. This balances usability for demo and security. In production, prefer server-managed
 * keys or secure platform stores.
 */
export async function generateAndStoreClientKeyPairSecure(storageKey = "client-keys-secure") {
  // Generate extractable keypair to export bytes
  const keyPair = await crypto.subtle.generateKey(
    {
      name: "RSA-OAEP",
      modulusLength: 2048,
      publicExponent: new Uint8Array([1, 0, 1]),
      hash: "SHA-256",
    },
    true, // extractable so we can export bytes
    ["encrypt", "decrypt"]
  );

  // Export raw bytes
  const pubSpki = await crypto.subtle.exportKey("spki", keyPair.publicKey); // ArrayBuffer
  const privPkcs8 = await crypto.subtle.exportKey("pkcs8", keyPair.privateKey); // ArrayBuffer

  // Store exported bytes (base64) in IndexedDB (NOT CryptoKey objects)
  await idbPut(`${storageKey}-public-spki-b64`, bufToBase64(pubSpki));
  await idbPut(`${storageKey}-private-pkcs8-b64`, bufToBase64(privPkcs8));
  await idbPut(`${storageKey}-meta`, JSON.stringify({ createdAt: Date.now() }));

  // Import back into CryptoKey objects:
  const publicKey = await crypto.subtle.importKey(
    "spki",
    pubSpki,
    { name: "RSA-OAEP", hash: "SHA-256" },
    true,
    ["encrypt"]
  );

  // Import private as non-extractable (false)
  const privateKey = await crypto.subtle.importKey(
    "pkcs8",
    privPkcs8,
    { name: "RSA-OAEP", hash: "SHA-256" },
    false,
    ["decrypt"]
  );

  const publicKeyB64 = bufToBase64(pubSpki);
  console.log("✅ Generated client keypair and stored exported bytes in IndexedDB.");

  return { publicKeyB64, publicKey, privateKey };
}

/**
 * Loads client key bytes from IndexedDB, imports to CryptoKey objects and returns them.
 * Returns null if not present.
 */
export async function loadClientKeyPairFromSecureStorage(storageKey = "client-keys-secure") {
  const pubB64 = await idbGet(`${storageKey}-public-spki-b64`);
  const privB64 = await idbGet(`${storageKey}-private-pkcs8-b64`);
  if (!pubB64 || !privB64) return null;

  const pubBuf = base64ToBuf(pubB64);
  const privBuf = base64ToBuf(privB64);

  const publicKey = await crypto.subtle.importKey(
    "spki",
    pubBuf,
    { name: "RSA-OAEP", hash: "SHA-256" },
    true,
    ["encrypt"]
  );

  const privateKey = await crypto.subtle.importKey(
    "pkcs8",
    privBuf,
    { name: "RSA-OAEP", hash: "SHA-256" },
    false,
    ["decrypt"]
  );

  return { publicKeyB64: pubB64, publicKey, privateKey };
}

/**
 * Ensure client keys exist in secure storage; if not, generate, store, and return them.
 */
export async function ensureClientKeysSecure(storageKey = "client-keys-secure") {
  const existing = await loadClientKeyPairFromSecureStorage(storageKey);
  if (existing) return existing;
  await generateAndStoreClientKeyPairSecure(storageKey);
  return await loadClientKeyPairFromSecureStorage(storageKey);
}

/* -------------------- Hybrid encryption (Frontend → Server) -------------------- */
/**
 * Hybrid encrypt object for server:
 * - generates AES-GCM key
 * - AES-GCM encrypts payload
 * - wraps AES key with server RSA public key (wrapKey)
 * - returns { encryptedKey, iv, cipherText, clientPublicKey }
 *
 * serverPublicKeyCryptoKey must be a CryptoKey (from fetchAndImportServerPublicKey)
 * clientPublicKeyB64 is optional base64 SPKI to let server encrypt responses to client
 */
export async function hybridEncryptForServer(obj, serverPublicKeyCryptoKey, clientPublicKeyB64 = null) {
  if (!appConfig.encryptionEnabled) {
    // Send plain JSON string if encryption disabled on frontend
    return JSON.stringify(obj);
  }

  if (!serverPublicKeyCryptoKey || !(serverPublicKeyCryptoKey instanceof CryptoKey)) {
    throw new Error("hybridEncryptForServer: serverPublicKeyCryptoKey must be a CryptoKey");
  }

  const plaintext = JSON.stringify(obj);

  // AES key (extractable true so we can wrap it)
  const aesKey = await crypto.subtle.generateKey({ name: "AES-GCM", length: 256 }, true, [
    "encrypt",
    "decrypt",
  ]);

  const iv = crypto.getRandomValues(new Uint8Array(12));
  const cipherBuffer = await crypto.subtle.encrypt({ name: "AES-GCM", iv }, aesKey, enc.encode(plaintext));

  // Wrap AES key with server RSA public key
  let wrappedKey;
  try {
    wrappedKey = await crypto.subtle.wrapKey("raw", aesKey, serverPublicKeyCryptoKey, { name: "RSA-OAEP" });
  } catch (err) {
    console.error("wrapKey failed. Check that serverPublicKeyCryptoKey is a valid CryptoKey.", err);
    throw err;
  }

  return {
    encryptedKey: bufToBase64(wrappedKey),
    iv: bufToBase64(iv.buffer),
    cipherText: bufToBase64(cipherBuffer),
    clientPublicKey: (clientPublicKeyB64 && typeof clientPublicKeyB64 === 'string') ? clientPublicKeyB64 : null,
  };
}

/* -------------------- Hybrid decryption (Server → Frontend) -------------------- */
/**
 * Decrypts server response that uses hybrid encryption.
 * clientPrivateKeyCryptoKey must be a CryptoKey (non-extractable is fine).
 */
export async function hybridDecryptFromServer(encryptedResponse, clientPrivateKeyCryptoKey) {
  if (!appConfig.encryptionEnabled) return encryptedResponse;

  if (!clientPrivateKeyCryptoKey || !(clientPrivateKeyCryptoKey instanceof CryptoKey)) {
    throw new Error("hybridDecryptFromServer: clientPrivateKeyCryptoKey must be a CryptoKey");
  }

  if (!encryptedResponse) throw new Error("Empty encrypted response");

  const { encryptedKey, iv, cipherText } = encryptedResponse;

  if (!encryptedKey || !iv || !cipherText) {
    throw new Error("Invalid encrypted response shape: missing encryptedKey/iv/cipherText");
  }

  const wrappedKeyBuf = base64ToBuf(encryptedKey);

  // Unwrap AES key using client's private RSA key
  const aesKey = await crypto.subtle.unwrapKey(
    "raw",
    wrappedKeyBuf,
    clientPrivateKeyCryptoKey,
    { name: "RSA-OAEP" },
    { name: "AES-GCM", length: 256 },
    true,
    ["decrypt"]
  );

  const ivBuf = new Uint8Array(base64ToBuf(iv));
  const ctBuf = new Uint8Array(base64ToBuf(cipherText));
  const plainBuf = await crypto.subtle.decrypt({ name: "AES-GCM", iv: ivBuf }, aesKey, ctBuf);
  return JSON.parse(dec.decode(plainBuf));
}

/* -------------------- Exports -------------------- */
export default {
  fetchAndImportServerPublicKey,
  generateAndStoreClientKeyPairSecure,
  loadClientKeyPairFromSecureStorage,
  ensureClientKeysSecure,
  hybridEncryptForServer,
  hybridDecryptFromServer,
};
