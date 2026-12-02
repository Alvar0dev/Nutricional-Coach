package com.nutricionalcoach.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.ProfileCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.client.config.SdkAdvancedClientOption;
import software.amazon.awssdk.http.TlsTrustManagersProvider;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.profiles.ProfileFile;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

/**
 * Configures the AWS SDK v2 {@link S3Client} when {@code aws.s3.enabled=true}.
 * Supports custom local endpoints, path-style access, custom PKCS12/JKS trust stores,
 * and isolated profile credentials files (e.g. AWS Emulator).
 */
@Configuration
@ConditionalOnProperty(name = "aws.s3.enabled", havingValue = "true")
public class S3ClientConfig {

    @Bean(destroyMethod = "close")
    public S3Client s3Client(
            @Value("${aws.region:eu-west-1}") String region,
            @Value("${aws.s3.endpoint:}") String endpoint,
            @Value("${aws.s3.pathStyleAccess:false}") boolean pathStyleAccess,
            @Value("${aws.s3.disableHostPrefixInjection:false}") boolean disableHostPrefixInjection,
            @Value("${aws.s3.trustStorePath:}") String trustStorePath,
            @Value("${aws.s3.trustStorePassword:}") String trustStorePassword,
            @Value("${aws.s3.trustStoreType:PKCS12}") String trustStoreType,
            @Value("${aws.s3.credentialsFile:}") String credentialsFile,
            @Value("${aws.s3.credentialsProfile:default}") String credentialsProfile,
            @Value("${aws.accessKeyId:}") String accessKeyId,
            @Value("${aws.secretAccessKey:}") String secretAccessKey) {
        String effectiveRegion = (region == null || region.isBlank()) ? "eu-west-1" : region.trim();
        S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(effectiveRegion))
                .forcePathStyle(pathStyleAccess)
                .credentialsProvider(resolveCredentialsProvider(
                        credentialsFile, credentialsProfile, accessKeyId, secretAccessKey));

        if (endpoint != null && !endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint.trim()));
        }

        if (disableHostPrefixInjection) {
            builder.overrideConfiguration(config -> config.putAdvancedOption(
                    SdkAdvancedClientOption.DISABLE_HOST_PREFIX_INJECTION, Boolean.TRUE));
        }

        if (trustStorePath != null && !trustStorePath.isBlank()) {
            builder.httpClientBuilder(ApacheHttpClient.builder()
                    .tlsTrustManagersProvider(buildTrustManagersProvider(
                            trustStorePath, trustStorePassword, trustStoreType)));
        }

        return builder.build();
    }

    private AwsCredentialsProvider resolveCredentialsProvider(
            String credentialsFile,
            String credentialsProfile,
            String accessKeyId,
            String secretAccessKey) {
        // Explicit credentials file overrides ambient static keys to keep local emulator runs isolated.
        if (credentialsFile != null && !credentialsFile.isBlank()) {
            Path path = Path.of(credentialsFile.trim());
            if (!Files.isRegularFile(path)) {
                throw new IllegalStateException("Configured AWS credentials file not found: " + path);
            }
            String effectiveProfile = (credentialsProfile == null || credentialsProfile.isBlank())
                    ? "default" : credentialsProfile.trim();
            ProfileFile profileFile = ProfileFile.builder()
                    .content(path)
                    .type(ProfileFile.Type.CREDENTIALS)
                    .build();
            return ProfileCredentialsProvider.builder()
                    .profileFile(profileFile)
                    .profileName(effectiveProfile)
                    .build();
        }

        if (accessKeyId != null && !accessKeyId.isBlank()
                && secretAccessKey != null && !secretAccessKey.isBlank()) {
            return StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(accessKeyId.trim(), secretAccessKey.trim()));
        }

        return DefaultCredentialsProvider.builder().build();
    }

    private TlsTrustManagersProvider buildTrustManagersProvider(
            String trustStorePath,
            String trustStorePassword,
            String trustStoreType) {
        Path path = Path.of(trustStorePath.trim());
        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException("Configured AWS S3 trust store not found: " + path);
        }

        String effectiveType = (trustStoreType == null || trustStoreType.isBlank())
                ? "PKCS12" : trustStoreType.trim();
        char[] passwordChars = (trustStorePassword == null || trustStorePassword.isEmpty())
                ? new char[0] : trustStorePassword.toCharArray();

        try (InputStream input = Files.newInputStream(path)) {
            KeyStore trustStore = KeyStore.getInstance(effectiveType);
            trustStore.load(input, passwordChars);
            TrustManagerFactory factory = TrustManagerFactory.getInstance(
                    TrustManagerFactory.getDefaultAlgorithm());
            factory.init(trustStore);
            TrustManager[] trustManagers = factory.getTrustManagers();
            return () -> trustManagers;
        } catch (IOException | GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to load AWS S3 trust store from: " + path, ex);
        }
    }
}
