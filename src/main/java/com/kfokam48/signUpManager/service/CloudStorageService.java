package com.kfokam48.signUpManager.service;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.amazonaws.services.s3.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.net.URL;
import java.time.Duration;
import java.util.Date;

@Service
@Slf4j
public class CloudStorageService {
    
    @Value("${aws.s3.bucket-name:signupmanager-documents}")
    private String bucketName;
    
    @Value("${aws.access-key:}")
    private String accessKey;
    
    @Value("${aws.secret-key:}")
    private String secretKey;
    
    @Value("${aws.region:eu-west-1}")
    private String region;
    
    @Value("${app.storage.use-cloud:false}")
    private boolean useCloud;
    
    private AmazonS3 s3Client;
    
    private AmazonS3 getS3Client() {
        if (s3Client == null && useCloud) {
            BasicAWSCredentials credentials = new BasicAWSCredentials(accessKey, secretKey);
            s3Client = AmazonS3ClientBuilder.standard()
                .withRegion(region)
                .withCredentials(new AWSStaticCredentialsProvider(credentials))
                .build();
        }
        return s3Client;
    }
    
    public String uploadDocument(File file, Long inscriptionId, String docType) {
        if (!useCloud) {
            log.info("Stockage cloud désactivé, utilisation du stockage local");
            return "local://" + file.getAbsolutePath();
        }
        
        try {
            String key = String.format("inscriptions/%d/%s/%s", inscriptionId, docType, file.getName());
            
            PutObjectRequest request = new PutObjectRequest(bucketName, key, file)
                .withCannedAcl(CannedAccessControlList.Private);
            
            // Encryption côté serveur
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setSSEAlgorithm(ObjectMetadata.AES_256_SERVER_SIDE_ENCRYPTION);
            request.setMetadata(metadata);
            
            getS3Client().putObject(request);
            
            log.info("Document uploadé vers S3: {}", key);
            return String.format("s3://%s/%s", bucketName, key);
            
        } catch (Exception e) {
            log.error("Erreur upload S3", e);
            return "local://" + file.getAbsolutePath();
        }
    }
    
    public String generatePresignedUrl(String s3Key, Duration expiration) {
        if (!useCloud) {
            return s3Key;
        }
        
        try {
            Date expirationDate = new Date(System.currentTimeMillis() + expiration.toMillis());
            URL url = getS3Client().generatePresignedUrl(bucketName, s3Key, expirationDate);
            return url.toString();
        } catch (Exception e) {
            log.error("Erreur génération URL présignée", e);
            return s3Key;
        }
    }
    
    public void deleteDocument(String s3Key) {
        if (!useCloud) {
            return;
        }
        
        try {
            getS3Client().deleteObject(bucketName, s3Key);
            log.info("Document supprimé de S3: {}", s3Key);
        } catch (Exception e) {
            log.error("Erreur suppression S3", e);
        }
    }
}
