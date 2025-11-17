package com.kfokam48.signUpManager.service;

import com.kfokam48.signUpManager.entity.Inscription;
import com.kfokam48.signUpManager.repository.InscriptionRepository;
import com.opencsv.CSVWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.StringWriter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class InscriptionExportService {
    
    private final InscriptionRepository inscriptionRepository;
    
    public byte[] exportToExcel(List<Long> ids) {
        List<Inscription> inscriptions = ids == null || ids.isEmpty() 
            ? inscriptionRepository.findAll() 
            : inscriptionRepository.findAllById(ids);
        
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Inscriptions");
            
            // Header
            Row headerRow = sheet.createRow(0);
            String[] headers = {"ID", "Nom", "Prénom", "Email", "Téléphone", "Date Naissance", 
                               "Formation", "Statut", "Date Inscription", "Agent Assigné", "Priorité"};
            
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }
            
            // Data
            int rowNum = 1;
            for (Inscription inscription : inscriptions) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(inscription.getId());
                row.createCell(1).setCellValue(inscription.getNom());
                row.createCell(2).setCellValue(inscription.getPrenom());
                row.createCell(3).setCellValue(inscription.getEmail());
                row.createCell(4).setCellValue(inscription.getTelephone());
                row.createCell(5).setCellValue(inscription.getDateNaissance());
                row.createCell(6).setCellValue(inscription.getFormationDemandee());
                row.createCell(7).setCellValue(inscription.getStatut().name());
                row.createCell(8).setCellValue(inscription.getDateInscription().toString());
                row.createCell(9).setCellValue(inscription.getAgentAssigne());
                row.createCell(10).setCellValue(inscription.getPriorite());
            }
            
            // Auto-size columns
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            
            workbook.write(out);
            log.info("Export Excel généré: {} inscriptions", inscriptions.size());
            return out.toByteArray();
            
        } catch (Exception e) {
            log.error("Erreur export Excel", e);
            return new byte[0];
        }
    }
    
    public String exportToCSV(List<Long> ids) {
        List<Inscription> inscriptions = ids == null || ids.isEmpty() 
            ? inscriptionRepository.findAll() 
            : inscriptionRepository.findAllById(ids);
        
        try (StringWriter sw = new StringWriter(); CSVWriter writer = new CSVWriter(sw)) {
            
            // Header
            String[] header = {"ID", "Nom", "Prénom", "Email", "Téléphone", "Date Naissance", 
                              "Formation", "Statut", "Date Inscription", "Agent Assigné", "Priorité"};
            writer.writeNext(header);
            
            // Data
            for (Inscription inscription : inscriptions) {
                String[] data = {
                    inscription.getId().toString(),
                    inscription.getNom(),
                    inscription.getPrenom(),
                    inscription.getEmail(),
                    inscription.getTelephone(),
                    inscription.getDateNaissance(),
                    inscription.getFormationDemandee(),
                    inscription.getStatut().name(),
                    inscription.getDateInscription().toString(),
                    inscription.getAgentAssigne(),
                    inscription.getPriorite().toString()
                };
                writer.writeNext(data);
            }
            
            log.info("Export CSV généré: {} inscriptions", inscriptions.size());
            return sw.toString();
            
        } catch (Exception e) {
            log.error("Erreur export CSV", e);
            return "";
        }
    }
}
