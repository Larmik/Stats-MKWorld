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

function requireAuth(request) {
    if (!request.auth) throw new HttpsError("unauthenticated", "Authentification requise");
}

function requireString(value, name) {
    if (typeof value !== "string" || value.length === 0 || value.length > 512) {
        throw new HttpsError("invalid-argument", `Paramètre invalide : ${name}`);
    }
    return value;
}

// Ne journalise ni code, ni token, ni corps de réponse.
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
        logger.warn(`Discord a répondu ${response.status} (${path})`);
        throw new HttpsError("failed-precondition", `Discord a répondu ${response.status}`);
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
    const response = await postDiscord("oauth2/token", {
        grant_type: "authorization_code",
        code,
        redirect_uri: redirectUri,
    });
    // Seul le token d'accès est rendu à l'app (pas le refresh token).
    const { access_token: accessToken } = await response.json();
    return { access_token: accessToken };
});

exports.revokeDiscordToken = onCall({ secrets: [clientSecret] }, async (request) => {
    requireAuth(request);
    const token = requireString(request.data?.token, "token");
    await postDiscord("oauth2/token/revoke", { token, token_type_hint: "access_token" });
    return {};
});
