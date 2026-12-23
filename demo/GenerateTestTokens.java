import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

/**
 * Generates real RS256-signed test JWTs using the project's RSA private key:
 *  - expired_token.txt (valid signature & issuer, expired 15 min ago)
 *  - wrong_issuer_token.txt (valid signature & expiry, wrong issuer)
 *
 * Run with: java demo/GenerateTestTokens.java [userId]
 */
public class GenerateTestTokens {

    private static final Base64.Encoder B64_URL = Base64.getUrlEncoder().withoutPadding();

    public static void main(String[] args) throws Exception {
        String userId = args.length > 0 ? args[0] : "1";
        Path privateKeyPath = Path.of("task-management-keys/private.pem");
        if (!Files.exists(privateKeyPath)) {
            privateKeyPath = Path.of("../task-management-keys/private.pem");
        }

        PrivateKey privateKey = loadPrivateKey(privateKeyPath);
        Instant now = Instant.now();

        // 1. Expired token (issued 30 min ago, expired 15 min ago)
        String expiredToken = signRs256(
                privateKey,
                "task-management-api",
                userId,
                now.minus(30, ChronoUnit.MINUTES).getEpochSecond(),
                now.minus(15, ChronoUnit.MINUTES).getEpochSecond()
        );

        // 2. Wrong-issuer token (valid expiry, wrong issuer)
        String wrongIssuerToken = signRs256(
                privateKey,
                "wrong-issuer-api",
                userId,
                now.getEpochSecond(),
                now.plus(15, ChronoUnit.MINUTES).getEpochSecond()
        );

        Path outDir = Path.of("demo");
        if (!Files.exists(outDir)) {
            outDir = Path.of(".");
        }
        Files.writeString(outDir.resolve("expired_token.txt"), expiredToken);
        Files.writeString(outDir.resolve("wrong_issuer_token.txt"), wrongIssuerToken);

        System.out.println("EXPIRED_TOKEN=" + expiredToken);
        System.out.println("WRONG_ISSUER_TOKEN=" + wrongIssuerToken);
    }

    private static PrivateKey loadPrivateKey(Path path) throws Exception {
        String pem = Files.readString(path);
        String stripped = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        byte[] decoded = Base64.getDecoder().decode(stripped);
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }

    private static String signRs256(PrivateKey privateKey, String issuer, String sub, long iat, long exp) throws Exception {
        String headerJson = "{\"alg\":\"RS256\",\"typ\":\"JWT\",\"kid\":\"task-management-key\"}";
        String payloadJson = String.format(
                "{\"iss\":\"%s\",\"sub\":\"%s\",\"iat\":%d,\"exp\":%d}",
                issuer, sub, iat, exp
        );

        String header = B64_URL.encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
        String payload = B64_URL.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = header + "." + payload;

        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(privateKey);
        sig.update(signingInput.getBytes(StandardCharsets.UTF_8));
        String signature = B64_URL.encodeToString(sig.sign());

        return signingInput + "." + signature;
    }
}
