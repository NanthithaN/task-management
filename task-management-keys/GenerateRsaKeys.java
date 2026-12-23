
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.nio.file.Files;
import java.nio.file.Path;

public class GenerateRsaKeys {

    public static void main(String[] args) throws Exception {

        // Generate a 2048-bit RSA key pair
        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);

        KeyPair keyPair = generator.generateKeyPair();

        RSAPrivateKey privateKey =
                (RSAPrivateKey) keyPair.getPrivate();

        RSAPublicKey publicKey =
                (RSAPublicKey) keyPair.getPublic();

        // Convert keys to Base64 PEM format
        String privatePem =
                "-----BEGIN PRIVATE KEY-----\n" +
                        Base64.getMimeEncoder(64, new byte[]{'\n'})
                                .encodeToString(privateKey.getEncoded()) +
                        "\n-----END PRIVATE KEY-----\n";

        String publicPem =
                "-----BEGIN PUBLIC KEY-----\n" +
                        Base64.getMimeEncoder(64, new byte[]{'\n'})
                                .encodeToString(publicKey.getEncoded()) +
                        "\n-----END PUBLIC KEY-----\n";

        // Save keys outside the project
        Files.writeString(
                Path.of("private.pem"), privatePem);

        Files.writeString(
                Path.of("public.pem"), publicPem);

        System.out.println("RSA keys generated successfully!");
    }
}

