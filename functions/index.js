// Échange et révocation du token Discord : le client secret ne quitte jamais le serveur.
const { setGlobalOptions } = require("firebase-functions");
const { onCall, HttpsError } = require("firebase-functions/https");
const { defineSecret, defineString } = require("firebase-functions/params");
const logger = require("firebase-functions/logger");

// Région à garder alignée avec DiscordDataSource ; maxInstances borne le coût en cas d'abus.
setGlobalOptions({ region: "europe-west1", maxInstances: 10 });

const clientId = defineString("DISCORD_API_CLIENT");
const clientSecret = defineSecret("DISCORD_API_SECRET");

// Doit rester identique à DiscordApi.REDIRECT_URI.
const REDIRECT_URIS = ["https://statsmkworld.com"];

// shortcut: quota en mémoire, propre à chaque instance, et un compte anonyme se recrée ;
// passer à App Check (`enforceAppCheck`) une fois l'app équipée.
const QUOTA = { calls: 10, windowMs: 10 * 60 * 1000 };
const recentCalls = new Map();

function requireAuth(request) {
    if (!request.auth) throw new HttpsError("unauthenticated", "Authentification requise");
    const now = Date.now();
    const isRecent = (time) => now - time < QUOTA.windowMs;
    // Les uid inactifs sont retirés pour borner la mémoire.
    for (const [uid, times] of recentCalls) {
        if (!times.some(isRecent)) recentCalls.delete(uid);
    }
    const times = (recentCalls.get(request.auth.uid) || []).filter(isRecent);
    if (times.length >= QUOTA.calls) throw new HttpsError("resource-exhausted", "Trop de demandes");
    recentCalls.set(request.auth.uid, [...times, now]);
}

function requireString(value, name) {
    if (typeof value !== "string" || value.length === 0 || value.length > 512) {
        throw new HttpsError("invalid-argument", `Paramètre invalide : ${name}`);
    }
    return value;
}

// Ne journalise ni code, ni token, ni corps de réponse (hors code d'erreur OAuth).
async function postDiscord(path, fields) {
    const basic = Buffer.from(`${clientId.value()}:${clientSecret.value()}`).toString("base64");
    const response = await fetch(`https://discord.com/api/${path}`, {
        method: "POST",
        headers: { Authorization: `Basic ${basic}` },
        body: new URLSearchParams(fields),
        signal: AbortSignal.timeout(30000),
    }).catch((error) => {
        logger.warn(`Discord injoignable (${path}) : ${error.name}`);
        throw new HttpsError("unavailable", "Discord injoignable");
    });
    if (!response.ok) {
        // Du corps, seul le code d'erreur OAuth est journalisé.
        const body = await response.json().catch(() => null);
        const reason = body?.error ? ` : ${body.error}` : "";
        logger.warn(`Discord a répondu ${response.status} (${path})${reason}`);
        // 401 : secret du serveur refusé ; les autres 4xx viennent de la demande (code expiré…).
        const code = response.status === 401 ? "internal"
            : response.status === 429 ? "resource-exhausted"
                : response.status >= 500 ? "unavailable" : "failed-precondition";
        throw new HttpsError(code, `Discord a répondu ${response.status}`);
    }
    return response;
}

exports.exchangeDiscordCode = onCall({ secrets: [clientSecret] }, async (request) => {
    requireAuth(request);
    const code = requireString(request.data?.code, "code");
    const redirectUri = requireString(request.data?.redirectUri, "redirectUri");
    if (!REDIRECT_URIS.includes(redirectUri)) {
        throw new HttpsError("invalid-argument", "Paramètre invalide : redirectUri");
    }
    const fields = { grant_type: "authorization_code", code, redirect_uri: redirectUri };
    // PKCE ; absent des versions de l'app qui n'ouvrent pas l'autorisation avec un `code_challenge`.
    if (request.data.codeVerifier !== undefined) {
        fields.code_verifier = requireString(request.data.codeVerifier, "codeVerifier");
    }
    const response = await postDiscord("oauth2/token", fields);
    // Seul le token d'accès est rendu à l'app (pas le refresh token). L'erreur de lecture n'est pas
    // journalisée telle quelle : elle peut citer le corps.
    const accessToken = await response.json().then((body) => body?.access_token).catch((error) => {
        logger.warn(`Réponse Discord illisible (oauth2/token) : ${error.name}`);
    });
    if (!accessToken) throw new HttpsError("unavailable", "Réponse Discord illisible");
    return { access_token: accessToken };
});

exports.revokeDiscordToken = onCall({ secrets: [clientSecret] }, async (request) => {
    requireAuth(request);
    const token = requireString(request.data?.token, "token");
    await postDiscord("oauth2/token/revoke", { token, token_type_hint: "access_token" });
    return {};
});
