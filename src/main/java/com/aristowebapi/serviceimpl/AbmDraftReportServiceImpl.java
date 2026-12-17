package com.aristowebapi.serviceimpl;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.aristowebapi.dao.AbmReportingDao;
import com.aristowebapi.dto.AbmDraftReportingDto;
import com.aristowebapi.dto.AbmReportingDto;
import com.aristowebapi.dto.HeaderDto;
import com.aristowebapi.dto.MonthlyDevelopmentReportDto;
import com.aristowebapi.dto.SelfAssessmentDto;
import com.aristowebapi.entity.AbmDraftReportEntity;
import com.aristowebapi.entity.ChemistAuditReport;
import com.aristowebapi.exception.DataNotFoundException;
import com.aristowebapi.repository.AbmDraftReportRepository;
import com.aristowebapi.repository.ChemistAuditReportRepository;
import com.aristowebapi.request.AbmReportingDraftRequest;
import com.aristowebapi.response.AuditSheetResponse;
import com.aristowebapi.response.FullReportResponse;
import com.aristowebapi.service.AbmDraftReportService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AbmDraftReportServiceImpl implements AbmDraftReportService {

    private final ObjectMapper objectMapper;
    private final AbmDraftReportRepository reportRepository;
    private final AbmReportingDao abmReportingDao;
    private final ChemistAuditReportRepository chemistRepository;

    // =====================================================
    // SAVE/INITIATE DRAFT
    // =====================================================
    
    @Transactional
    @Override
    public FullReportResponse saveAbmDraftReport(
            AbmReportingDraftRequest abmReportingDraftRequest) {

     	
        try {

        	System.out.println("logiid ki value "+abmReportingDraftRequest.getLoginId());
            String nextMnthCode = abmReportingDao.getMonthCode(abmReportingDraftRequest.getLoginId());
            int mnthCode=0;
            int myear=0;
            System.out.println("nextmnthcode is "+nextMnthCode);
            if(nextMnthCode!=null)
            {
            	String result[]=nextMnthCode.split("\\|");
            	System.out.println("result mai value "+result[0]+" ****  "+result[1]);
            	
            	try {
					mnthCode = Integer.parseInt(result[0]);
					myear = Integer.parseInt(result[1]);
					abmReportingDraftRequest.setMyear(myear);
					
					System.out.println("NEXT MONTH CODE "+mnthCode+" "+myear);
				} catch (Exception e) {
					System.out.println("catch mai aaya kya ");
		              mnthCode = abmReportingDao.getMonthCode(abmReportingDraftRequest.getMyear(),abmReportingDraftRequest.getMnthCode());
				}
            }
            else
            {
            	System.out.println("else  mai aaya kya ****");
            	
              mnthCode = abmReportingDao.getMonthCode(abmReportingDraftRequest.getMyear(),abmReportingDraftRequest.getMnthCode());
            	
            }
        	abmReportingDraftRequest.setMnthCode(mnthCode);
            
            // 🔹 Check existing draft
            Optional<AbmDraftReportEntity> existingDraft =
                    reportRepository.findByLoginIdAndMnthCodeAndMyear(
                            abmReportingDraftRequest.getLoginId(),
                            mnthCode,
                            abmReportingDraftRequest.getMyear());

            System.out.println(abmReportingDraftRequest.getLoginId()+" mnthcode "+mnthCode+" year "+abmReportingDraftRequest.getMyear());
            
            if (existingDraft.isPresent()) {

                AbmDraftReportEntity entity = existingDraft.get();

                System.out.println("inside exist "+entity.getDraftStatus());
                // 🚫 If already FINAL → DO NOTHING
                if ("FINAL".equalsIgnoreCase(entity.getDraftStatus())) {

                    FullReportResponse response =
                        objectMapper.readValue(entity.getDraftJson(), FullReportResponse.class);

                    response.setAbmDraftStatus("FINAL");

                    return response;
                }                
                // 🔹 If draft exists but not FINAL → return existing draft
                if (entity.getDraftJson() != null) {
                    return objectMapper.readValue(entity.getDraftJson(), FullReportResponse.class);
                }
            }

            // 🔹 Fetch Reporting Details
            List<AbmReportingDto> reportingList =
                    abmReportingDao.getLine1Reporting(abmReportingDraftRequest.getLoginId());
           String loginName=abmReportingDao.getloginName(abmReportingDraftRequest.getLoginId());
            AbmReportingDto abmReportingDto =
                    reportingList != null && !reportingList.isEmpty()
                            ? reportingList.get(0)
                            : null;

                       // allowed for creation or not     
                            if (abmReportingDto == null) {
                                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reporting structure not found");
                            }
                            System.out.println("login name is "+loginName);
                            int loginEmpCode = Integer.parseInt(loginName);

                            if (abmReportingDto.getLine1_empcode() != loginEmpCode) {
                                throw new DataNotFoundException("User not allowed to Create Draft");
                            }                            
                           
            // 🔹 Header Preparation
            HeaderDto header = new HeaderDto();

            if (abmReportingDto != null) {
                header.setFromName(abmReportingDto.getLine1_empname());
                header.setDesignation(abmReportingDto.getLine1_desg());
                header.setHq(abmReportingDto.getLine1_name());
                header.setTo(abmReportingDto.getLine2_desg() + " :" + abmReportingDto.getLine2_empname());
                header.setCc(abmReportingDto.getLine3_desg() + " :" + abmReportingDto.getLine3_empname());
                header.setDate(abmReportingDraftRequest.getEntryDate());
            }

            // 🔹 Report DTO
            MonthlyDevelopmentReportDto reportDto = new MonthlyDevelopmentReportDto();

            reportDto.setCompany("Aristo");
            reportDto.setMonth(mnthCode);
            reportDto.setReportTitle("ABM");
            reportDto.setYear(abmReportingDraftRequest.getMyear());
            reportDto.setCreatedBy(abmReportingDraftRequest.getLoginId());
            reportDto.setDivCode(abmReportingDraftRequest.getDivCode());
            reportDto.setDepoCode(abmReportingDraftRequest.getDepoCode());
            reportDto.setHqCode(abmReportingDraftRequest.getHqCode());
            reportDto.setLine1EmpCode(abmReportingDto.getLine1_empcode());
            reportDto.setLine1EmpName(abmReportingDto.getLine1_empname());
            reportDto.setLine2EmpCode(abmReportingDto.getLine2_empcode());
            reportDto.setLine2EmpName(abmReportingDto.getLine2_empname());
            reportDto.setLine3EmpCode(abmReportingDto.getLine3_empcode());
            reportDto.setLine3EmpName(abmReportingDto.getLine3_empname());
            reportDto.setLine1Name(abmReportingDto.getLine1_name());

            // 🔹 Response Object
            FullReportResponse response = new FullReportResponse();

            response.setAbmDraftStatus("Draft");
            response.setReport(reportDto);
            response.setDoctors(new ArrayList<>());
            response.setMrs(new ArrayList<>());
            response.setHeader(header);
            response.setSelfAssessment(new SelfAssessmentDto());

            // 🔹 Create Draft Entity
            AbmDraftReportEntity entity = new AbmDraftReportEntity();

            entity.setDraftStatus("Draft");
            entity.setEntryDate(abmReportingDraftRequest.getEntryDate());
            entity.setLoginId(abmReportingDraftRequest.getLoginId());
            entity.setMnthCode(mnthCode);
            entity.setMyear(abmReportingDraftRequest.getMyear());
            entity.setDivCode(abmReportingDraftRequest.getDivCode());
            entity.setDepoCode(abmReportingDraftRequest.getDepoCode());
            entity.setHqCode(abmReportingDraftRequest.getHqCode());

            if (abmReportingDto != null) {
                entity.setEmpCode(abmReportingDto.getLine1_empcode());
                entity.setLine1EmpName(abmReportingDto.getLine1_empname());
                entity.setLine2EmpCode(abmReportingDto.getLine2_empcode());
                entity.setLine2EmpName(abmReportingDto.getLine2_empname());
                entity.setLine3EmpCode(abmReportingDto.getLine3_empcode());
                entity.setLine3EmpName(abmReportingDto.getLine3_empname());
                entity.setLine1Name(abmReportingDto.getLine1_name());
            }

            // 🔹 Save Draft First Time
            AbmDraftReportEntity saved = reportRepository.save(entity);

            response.setAbmDraftId(saved.getDraftId());

            // 🔹 Convert to JSON
            String jsonString = objectMapper.writeValueAsString(response);

            saved.setDraftJson(jsonString);

            reportRepository.save(saved);

            // ============================
            // 1️⃣ initiate chemist audit form
            // ============================

            ChemistAuditReport report = new ChemistAuditReport();

            report.setAbmDraftId(saved.getDraftId());
            report.setEntryDate(abmReportingDraftRequest.getEntryDate());
            report.setDivCode(abmReportingDraftRequest.getDivCode());
            report.setDepoCode(abmReportingDraftRequest.getDepoCode());
            report.setHq(abmReportingDraftRequest.getHqCode());
            report.setMonthCode(mnthCode);
            report.setMyear(abmReportingDraftRequest.getMyear());
            report.setMonth(0);
            report.setEmpCode(abmReportingDto.getLine1_empcode());
            report.setLoginId(abmReportingDraftRequest.getLoginId());
            report.setAuditReportStatus("DRAFT");
            report.setAuditReportTitle("CHEMIST AUDIT REPORT - " + mnthCode + " ABM");

            report.setAuditInnerSheetIds(new ArrayList<>());

            report = chemistRepository.save(report);

            // ============================
            // 2️⃣ Build JSON WITH ID
            // ============================

            AuditSheetResponse response1 = new AuditSheetResponse();

            response1.setAuditReportTitle(report.getAuditReportTitle());
            response1.setAuditReportId(report.getAuditReportId());
            response1.setAuditInnerSheetId(0L);
            response1.setAuditReportStatus(report.getAuditReportStatus());
            response1.setSheets(new ArrayList<>());

            String draftJson = objectMapper.writeValueAsString(response1);

            // ============================
            // 3️⃣ Update JSON
            // ============================

            report.setDraftJson(draftJson);

            chemistRepository.save(report);

            return response;

        }
        catch (DataIntegrityViolationException e) {
            return null;
        }
        catch (Exception e) {
            throw new RuntimeException("Error saving draft report", e);
        }
    }
    
/*    @Transactional
    @Override
    public FullReportResponse saveAbmDraftReport(
            AbmReportingDraftRequest abmReportingDraftRequest) {

        int mnthCode = abmReportingDao.getMonthCode(
                abmReportingDraftRequest.getMyear(),
                abmReportingDraftRequest.getMnthCode());

    	
    	boolean exists = reportRepository
                .existsByLoginIdAndMnthCodeAndMyear(
                		abmReportingDraftRequest.getLoginId(),
                        mnthCode,
                        abmReportingDraftRequest.getMyear()
                );

        if (exists) {
            return null; // NO exception → NO rollback
        }
    	
 
 
        abmReportingDraftRequest.setMnthCode(mnthCode);

        List<AbmReportingDto> reportingList =
                abmReportingDao.getLine1Reporting(abmReportingDraftRequest.getLoginId());

        AbmReportingDto abmReportingDto =
                reportingList != null && !reportingList.isEmpty()
                        ? reportingList.get(0)
                        : null;

        HeaderDto header = new HeaderDto();
        if (abmReportingDto != null) {
            header.setFromName(abmReportingDto.getLine1_empname());
            header.setDesignation(abmReportingDto.getLine1_desg());
            header.setHq(abmReportingDto.getLine1_name());
            header.setTo(abmReportingDto.getLine2_desg() + " :" + abmReportingDto.getLine2_empname());
            header.setCc(abmReportingDto.getLine3_desg() + " :" + abmReportingDto.getLine3_empname());
            header.setDate(abmReportingDraftRequest.getEntryDate());
        }

        MonthlyDevelopmentReportDto reportDto = new MonthlyDevelopmentReportDto();
        reportDto.setCompany("Aristo");
        reportDto.setMonth(mnthCode);
        reportDto.setReportTitle("ABM");
        reportDto.setYear(abmReportingDraftRequest.getMyear());
        reportDto.setCreatedBy(abmReportingDraftRequest.getLoginId());
        reportDto.setDivCode(abmReportingDraftRequest.getDivCode());
        reportDto.setDepoCode(abmReportingDraftRequest.getDepoCode());
        reportDto.setHqCode(abmReportingDraftRequest.getHqCode());

        FullReportResponse response = new FullReportResponse();
        response.setAbmDraftStatus("Draft");
        response.setReport(reportDto);
        response.setDoctors(new ArrayList<>());
        response.setMrs(new ArrayList<>());
        response.setHeader(header);
        response.setSelfAssessment(new SelfAssessmentDto());

        try {
            String jsonString = null;

            AbmDraftReportEntity entity = new AbmDraftReportEntity();
            entity.setDraftJson(jsonString);
            entity.setDraftStatus("Draft");
            entity.setEntryDate(abmReportingDraftRequest.getEntryDate());
            entity.setLoginId(abmReportingDraftRequest.getLoginId());
            entity.setMnthCode(mnthCode);
            entity.setMyear(abmReportingDraftRequest.getMyear());
            entity.setDivCode(abmReportingDraftRequest.getDivCode());
            entity.setDepoCode(abmReportingDraftRequest.getDepoCode());
            entity.setHqCode(abmReportingDraftRequest.getHqCode());
            entity.setEmpCode(abmReportingDto.getLine1_empcode());

            AbmDraftReportEntity saved = reportRepository.save(entity);
            response.setAbmDraftId(saved.getDraftId());
            jsonString = objectMapper.writeValueAsString(response);
            entity.setDraftJson(jsonString);
            saved = reportRepository.save(entity);
            
           
            
            // ============================
            // 1️⃣ initiate chemist audit form  
            // ============================
            ChemistAuditReport report = new ChemistAuditReport();

            report.setAbmDraftId(saved.getDraftId());
            report.setEntryDate(abmReportingDraftRequest.getEntryDate());
            report.setDivCode(abmReportingDraftRequest.getDivCode());
            report.setDepoCode(abmReportingDraftRequest.getDepoCode());
            report.setHq(abmReportingDraftRequest.getHqCode());
            report.setMonthCode(mnthCode);
            report.setMyear(abmReportingDraftRequest.getMyear());
            report.setMonth(0);
//            report.setMonth(abmReportingDraftRequest.getMonth());
            report.setEmpCode(abmReportingDto.getLine1_empcode());
            report.setLoginId(abmReportingDraftRequest.getLoginId());
            report.setAuditReportStatus("DRAFT");
            report.setAuditReportTitle("CHEMIST AUDIT REPORT - "+ mnthCode + " ABM");

            report.setAuditInnerSheetIds(new ArrayList<Long>());

            // save once to get ID
            report = chemistRepository.save(report);

            // ============================
            // 2️⃣ Build JSON WITH ID
            // ============================
            AuditSheetResponse response1 = new AuditSheetResponse();

            response1.setAuditReportTitle(report.getAuditReportTitle());
            response1.setAuditReportId(report.getAuditReportId());
            response1.setAuditInnerSheetId(0L); // or null    
            response1.setAuditReportStatus(report.getAuditReportStatus());
            response1.setSheets(new ArrayList<>());

           
            String draftJson=null;
    		try {
    			draftJson = objectMapper.writeValueAsString(response1);
    		} catch (JsonProcessingException e) {
    			// TODO Auto-generated catch block
    			e.printStackTrace();
    		}

            // ============================
            // 3️⃣ Update JSON
            // ============================
            report.setDraftJson(draftJson);

            chemistRepository.save(report);

            
            return response;

        } 
        catch (DataIntegrityViolationException e) {
            // duplicate entry
            return null;
        }
        catch (Exception e) {
            throw new RuntimeException("Error saving draft report", e);
        }
    }

*/    

    
    // =====================================================
    // UPDATE DRAFT
    // =====================================================
    @Override
    public String updateAbmDraftReport(String draftJson) throws Exception {

        Long id = extractId(draftJson);
        String status = extractDraftStatus(draftJson);

        AbmDraftReportEntity entity = reportRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Draft not found: " + id));

        entity.setDraftJson(draftJson);
        entity.setDraftStatus(status);

        reportRepository.save(entity);
        return draftJson;
    }

    // =====================================================
    // GET RAW JSON BY DRAFT ID  ✅ USED BY CONTROLLER
    // =====================================================
    @Override
    public Map<String, Object> getDraftJsonByDraftId(Long draftId) {

        AbmDraftReportEntity draft = reportRepository.findById(draftId)
                .orElseThrow(() ->
                        new RuntimeException("Draft not found for id " + draftId));

        Long auditReportId = chemistRepository
                .findByAbmDraftId(draftId)
                .map(ChemistAuditReport::getAuditReportId)
                .orElse(null);

        try {
            ObjectMapper mapper = new ObjectMapper();

            // Read original JSON as LinkedHashMap (preserves order)
            LinkedHashMap<String, Object> originalMap =
                    mapper.readValue(draft.getDraftJson(), LinkedHashMap.class);

            // Create new ordered map
            LinkedHashMap<String, Object> orderedMap = new LinkedHashMap<>();

            // 1️⃣ First two fields
            orderedMap.put("abm_draft_id", originalMap.get("abm_draft_id"));
            orderedMap.put("abm_draft_status", originalMap.get("abm_draft_status"));

            // 2️⃣ Insert audit_report_id HERE
            orderedMap.put("audit_report_id", auditReportId);

            // 3️⃣ Add remaining fields except the first two
            originalMap.forEach((key, value) -> {
                if (!key.equals("abm_draft_id") &&
                    !key.equals("abm_draft_status")) {
                    orderedMap.put(key, value);
                }
            });

            return orderedMap;

        } catch (Exception e) {
            throw new RuntimeException("Error parsing draft JSON", e);
        }
    }
    // =====================================================
    // HELPERS
    // =====================================================
    private Long extractId(String json) throws Exception {
        JsonNode rootNode = objectMapper.readTree(json);
        return rootNode.get("abm_draft_id").asLong();
    }

    private String extractDraftStatus(String json) throws Exception {
        JsonNode rootNode = objectMapper.readTree(json);
        return rootNode.get("abm_draft_status").asText();
    }

    // =====================================================
    // LIST BY MONTH & YEAR
    // =====================================================
 /*   @Override
    public List<AbmDraftReportingDto> getByMonthAndYearAndLoginId(
            int month, int year, int loginId) {

        List<AbmReportingDto> reportingList = abmReportingDao.getLine1Reporting(loginId);
        final String loginName =
                (reportingList != null && !reportingList.isEmpty())
                        ? reportingList.get(0).getLine1_empname()
                        : null;
                        
       final String terName =
                (reportingList != null && !reportingList.isEmpty())
                ? reportingList.get(0).getLine1_name()
                : null;
               
                // here  i want loop of reporting list
                
               int empCode=from reportinglist empcode ;  and find by findByMnthCodeAndMyearAndEmpCode 
                
        return reportRepository
                .findByMnthCodeAndMyearAndLoginId(month, year, loginId)
                .stream()
                .map(entity -> {
                    AbmDraftReportingDto dto = new AbmDraftReportingDto(entity);
                     dto.setLoginName(loginName); 
                     dto.setTerName(terName); // ✅ NO ERROR
                    return dto;
                })
                .collect(Collectors.toList());
    }
*/
    
    
    @Override
    public List<AbmDraftReportingDto> getByMonthAndYearAndLoginId(
            int month, int year, int loginId) {

        List<AbmReportingDto> reportingList = abmReportingDao.getLine1Reporting(loginId);

        List<AbmDraftReportingDto> finalList = new ArrayList<>();

        if (reportingList != null) {

            // store unique empCode
            Map<Integer, AbmReportingDto> uniqueEmpMap = new HashMap<>();

            for (AbmReportingDto reporting : reportingList) {
                uniqueEmpMap.putIfAbsent(reporting.getLine1_empcode(), reporting);
            }

            // loop only unique empCodes
            for (Map.Entry<Integer, AbmReportingDto> entry : uniqueEmpMap.entrySet()) {

                int empCode = entry.getKey();
                AbmReportingDto reporting = entry.getValue();


                List<AbmDraftReportingDto> temp =
                        reportRepository
                                .findByMnthCodeAndMyearAndEmpCode(month, year, empCode)
                                .stream()
                                .map(entity -> {
                                    AbmDraftReportingDto dto = new AbmDraftReportingDto(entity);
                                    return dto;
                                })
                                .collect(Collectors.toList());

                finalList.addAll(temp);
            }
        }

        return finalList;
    }    
    // =====================================================
    // LIST BY DIV_CODE & DEPO_cODE AND MONTH & YEAR
    // =====================================================

    
    @Override
    public List<AbmDraftReportingDto> getByDivCodeAndMnthCodeAndMyear(
            int divCode, int mnthCode, int myear, int loginId) {

        List<Integer> depoCodes = reportRepository.findDepoCodesByUserId(loginId);

        return reportRepository
                .findByDivCodeAndMnthCodeAndMyearAndDepoCodeIn(divCode, mnthCode, myear, depoCodes)
                .stream()
                .map(entity -> {

                    AbmDraftReportingDto dto = new AbmDraftReportingDto(entity);
                   
                    return dto;
                })
                .collect(Collectors.toList());
    }
    
/*	@Override
	public List<AbmDraftReportingDto> getByDivCodeAndMnthCodeAndMyear(int divCode, int mnthCode, int myear) {
		

  
        return reportRepository
                .findByDivCodeAndMnthCodeAndMyear(divCode,mnthCode,myear)
                .stream()
                .map(entity -> {
                    AbmDraftReportingDto dto = new AbmDraftReportingDto(entity);
                    List<AbmReportingDto> reportingList = abmReportingDao.getLine1Reporting(dto.getLoginId());
                    final String loginName =
                            (reportingList != null && !reportingList.isEmpty())
                                    ? reportingList.get(0).getLine1_empname()
                                    : null;
                    dto.setLoginName(loginName); 
                    final String terName =
                            (reportingList != null && !reportingList.isEmpty())
                                    ? reportingList.get(0).getLine1_name()
                                    : null;
                    dto.setTerName(terName); 
                    return dto;
                })
                .collect(Collectors.toList());
    
	}
*/
	@Override
	public List<AbmDraftReportingDto> getMissingAbmReportingList(int myear, int divCode, int mnthCode,int userType,int loginId) {

		
//	       List<AbmReportingDto> psrdataList = abmReportingDao.getLine1Reporting(loginId);
//			int empCode=psrdataList.get(0).getLine1_empcode();

		int mthcode=abmReportingDao.getMonthCode(myear, mnthCode);
		List<Object[]> reportingList = abmReportingDao.getMissingAbmReportingList(myear,divCode,mthcode,userType,loginId);
		
 		   
		List<AbmDraftReportingDto> dataList = new ArrayList();
		int size=reportingList.size();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
		
		 for (Object[] row : reportingList) {

		        AbmDraftReportingDto dto = new AbmDraftReportingDto(); // ✅ inside loop

		        dto.setHqCode(0);
		        dto.setDivCode(divCode);
		        dto.setMnthCode(mthcode);
		        dto.setMyear(myear);
		        dto.setDepoCode(((Number) row[0]).intValue());
		        dto.setEmpCode(Integer.parseInt(row[2].toString()));
		        dto.setLoginName((String) row[3]);
		        dto.setTerName((String) row[1]);
		        dto.setDraftStatus((String) row[4]);
		        dto.setDraftId(0L);
		        dto.setEntryDate(LocalDate.now().format(formatter));
		        dataList.add(dto);
		    }
		return dataList;
	}


}
