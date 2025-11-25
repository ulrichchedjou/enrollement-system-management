package com.kfokam48.signUpManager.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;

@Component
@Slf4j
public class ClamAVClient {
    private final String host;
    private final int port;
    
    public ClamAVClient(String host, int port) {
        this.host = host;
        this.port = port;
    }
    
    public AntivirusService.ScanResult scan(byte[] data) throws IOException {
        try (Socket socket = new Socket(host, port);
             OutputStream out = socket.getOutputStream();
             InputStream in = socket.getInputStream()) {
            
            // Send INSTREAM command
            out.write("zINSTREAM\0".getBytes());
            out.flush();
            
            // Send file data in chunks
            int chunkSize = 2048;
            for (int i = 0; i < data.length; i += chunkSize) {
                int length = Math.min(chunkSize, data.length - i);
                
                // Send chunk size (4 bytes, network byte order)
                out.write(new byte[]{
                    (byte)(length >> 24),
                    (byte)(length >> 16),
                    (byte)(length >> 8),
                    (byte)length
                });
                
                // Send chunk data
                out.write(data, i, length);
            }
            
            // Send zero-length chunk to signal end
            out.write(new byte[]{0, 0, 0, 0});
            out.flush();
            
            // Read response
            byte[] response = new byte[1024];
            int bytesRead = in.read(response);
            String result = new String(response, 0, bytesRead).trim();
            
            log.debug("ClamAV response: {}", result);
            
            if (result.contains("OK")) {
                return new AntivirusService.ScanResult(true, "CLEAN", null);
            } else if (result.contains("FOUND")) {
                String signature = extractSignature(result);
                return new AntivirusService.ScanResult(false, "INFECTED", signature);
            } else {
                return new AntivirusService.ScanResult(false, "ERROR", result);
            }
        }
    }
    
    private String extractSignature(String response) {
        // Extract virus signature from response like "stream: Eicar-Test-Signature FOUND"
        String[] parts = response.split(":");
        if (parts.length > 1) {
            return parts[1].replace("FOUND", "").trim();
        }
        return "UNKNOWN";
    }
}
