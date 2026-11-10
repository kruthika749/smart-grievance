package com.smartgrievance.smart_grievance;

import com.smartgrievance.smart_grievance.ml.CategoryService;
import com.smartgrievance.smart_grievance.ml.PriorityService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    private final GrievanceRepository grievanceRepository;
    private final CategoryService categoryService;
    private final PriorityService priorityService;
    private final DuplicateGrievanceService duplicateGrievanceService;
    private final NotificationService notificationService;
    private final CommunityIssueService communityIssueService;
    private final LocationIntelligenceService locationIntelligenceService;
    private final AIResolutionVerificationService aiResolutionVerificationService;
    private final SLARiskPredictionService slaRiskPredictionService;
    private final CommunityAnalyticsService communityAnalyticsService;

    public HomeController(
            GrievanceRepository grievanceRepository,
            CategoryService categoryService,
            PriorityService priorityService,
            DuplicateGrievanceService duplicateGrievanceService,
            NotificationService notificationService,
            CommunityIssueService communityIssueService,
            LocationIntelligenceService locationIntelligenceService,
            AIResolutionVerificationService aiResolutionVerificationService,
            SLARiskPredictionService slaRiskPredictionService,
            CommunityAnalyticsService communityAnalyticsService) {

        this.grievanceRepository = grievanceRepository;
        this.categoryService = categoryService;
        this.priorityService = priorityService;
        this.duplicateGrievanceService = duplicateGrievanceService;
        this.notificationService = notificationService;
        this.communityIssueService = communityIssueService;
        this.locationIntelligenceService = locationIntelligenceService;
        this.aiResolutionVerificationService = aiResolutionVerificationService;
        this.slaRiskPredictionService = slaRiskPredictionService;
        this.communityAnalyticsService = communityAnalyticsService;
    }

    // Submit grievance
    @PostMapping("/submit")
    public String submitGrievance(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String grievance,
            @RequestParam String location,
            @RequestParam(defaultValue = "Medium") String priority,
            @RequestParam Integer userId,
            @RequestParam(value = "evidenceFile", required = false)
            MultipartFile evidenceFile) {

        // AI category prediction
        String category =
                categoryService.predictCategory(grievance);

        String categoryReason =
                categoryService.explainCategory(grievance);

        // Duplicate grievance detection
        Grievance similarGrievance =
                duplicateGrievanceService.findSimilarGrievance(
                        grievance,
                        location,
                        category
                );

        // ML-based priority prediction
        String predictedPriority =
                priorityService.predictPriority(grievance);

        String priorityReason =
                priorityService.explainPriority(grievance);

        // Department assignment
        String department = getDepartment(category);

        // SLA calculation
        int slaHours = getSlaHours(predictedPriority);

        LocalDateTime slaDeadline =
                LocalDateTime.now().plusHours(slaHours);

        // Create grievance
        Grievance g = new Grievance();

        g.setName(name);
        g.setEmail(email);
        g.setUserId(userId);
        g.setGrievance(grievance);
        g.setLocation(location);
        g.setStatus("Pending");

        g.setCategory(category);
        g.setCategoryReason(categoryReason);

        g.setPriority(predictedPriority);
        g.setPriorityReason(priorityReason);

        g.setDepartment(department);

        g.setSlaHours(slaHours);
        g.setSlaDeadline(slaDeadline);
        g.setDeadline(slaDeadline);

        g.setEscalationStatus("Not Escalated");
        g.setVerificationStatus("Pending");

        // Citizen evidence is optional
        try {
            String savedEvidenceName =
                    saveEvidenceFile(evidenceFile);

            g.setEvidence(savedEvidenceName);

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );

        } catch (IOException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to save evidence file.",
                    e
            );
        }

        grievanceRepository.save(g);

        // Community issue analysis
        CommunityIssueService.CommunityIssueResult communityResult =
                communityIssueService.analyzeCommunityIssue(
                        location,
                        category
                );

        // Notification
        notificationService.createNotification(
                userId,
                "Grievance Submitted",
                "Your grievance has been submitted successfully. "
                        + "Category: " + category
                        + ", Department: " + department
                        + ", Priority: " + predictedPriority,
                "GRIEVANCE_SUBMITTED"
        );

        // Duplicate detection message
        String duplicateMessage;

        if (similarGrievance != null) {

            duplicateMessage =
                    "<div style='margin-top:20px;padding:15px;"
                    + "background:#fff4d6;border-radius:10px;'>"
                    + "<strong>⚠ Similar grievance detected</strong><br><br>"
                    + "Existing Grievance ID: #"
                    + similarGrievance.getId()
                    + "<br>"
                    + "Category: "
                    + similarGrievance.getCategory()
                    + "<br>"
                    + "Location: "
                    + similarGrievance.getLocation()
                    + "<br>"
                    + "Status: "
                    + similarGrievance.getStatus()
                    + "</div>";

        } else {

            duplicateMessage =
                    "<div style='margin-top:20px;padding:15px;"
                    + "background:#e8f7ee;border-radius:10px;'>"
                    + "<strong>✓ No similar grievance detected</strong>"
                    + "</div>";
        }

        // Submission response
        return "Grievance submitted successfully!<br><br>"
                + "User ID: " + userId + "<br>"
                + "Name: " + name + "<br>"
                + "Email: " + email + "<br>"
                + "Grievance: " + grievance + "<br>"
                + "Location: " + location + "<br>"
                + "AI Category: " + category + "<br>"
                + "Category Reason: " + categoryReason + "<br>"
                + "AI Priority: " + predictedPriority + "<br>"
                + "Priority Reason: " + priorityReason + "<br>"
                + "Department: " + department + "<br>"
                + "SLA: " + slaHours + " hours<br>"
                + "SLA Deadline: " + slaDeadline + "<br>"
                + "Escalation: Not Escalated<br>"
                + "Status: Pending"
                + "<br>Community Issue: "
                + (communityResult.isCommunityIssueDetected()
                        ? "YES"
                        : "NO")
                + "<br>Related Grievances: "
                + communityResult.getRelatedGrievanceCount()
                + "<br>Community Analysis: "
                + communityResult.getMessage()
                + duplicateMessage;
    }

    // Save citizen evidence
    private String saveEvidenceFile(
            MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {
            return null;
        }

        String originalName = file.getOriginalFilename();

        if (originalName == null || !originalName.contains(".")) {
            throw new IllegalArgumentException(
                    "Invalid evidence file name."
            );
        }

        String extension = originalName.substring(
                originalName.lastIndexOf('.') + 1
        ).toLowerCase();

        long size = file.getSize();

        if (extension.equals("jpg")
                || extension.equals("jpeg")
                || extension.equals("png")
                || extension.equals("pdf")) {

            if (size > 10L * 1024 * 1024) {
                throw new IllegalArgumentException(
                        "JPG, JPEG, PNG and PDF files must not exceed 10 MB."
                );
            }

        } else if (extension.equals("mp4")) {

            if (size > 50L * 1024 * 1024) {
                throw new IllegalArgumentException(
                        "MP4 videos must not exceed 50 MB."
                );
            }

        } else {

            throw new IllegalArgumentException(
                    "Only JPG, JPEG, PNG, PDF and MP4 files are allowed."
            );
        }

        String generatedName =
                UUID.randomUUID() + "." + extension;

        Path uploadDirectory =
                Paths.get("uploads", "evidence");

        Files.createDirectories(uploadDirectory);

        Path destination =
                uploadDirectory.resolve(generatedName);

        Files.copy(
                file.getInputStream(),
                destination,
                StandardCopyOption.REPLACE_EXISTING
        );

        return generatedName;
    }

    // SLA calculation
    private int getSlaHours(String priority) {

        switch (priority.toUpperCase()) {

            case "CRITICAL":
                return 4;

            case "HIGH":
                return 24;

            case "MEDIUM":
                return 48;

            case "LOW":
                return 72;

            default:
                return 48;
        }
    }

    // Department assignment
    private String getDepartment(String category) {

        switch (category.toUpperCase()) {

            case "ROAD":
                return "Roads & Infrastructure";

            case "WATER":
                return "Water Supply";

            case "ELECTRICITY":
                return "Electricity Department";

            case "WASTE":
                return "Solid Waste Management";

            case "DRAINAGE":
                return "Drainage & Sewage";

            case "STREETLIGHT":
                return "Streetlight Department";

            case "PUBLIC_SAFETY":
                return "Public Safety Department";

            case "HEALTHCARE":
                return "Health Department";

            case "EDUCATION":
                return "Education Department";

            case "PUBLIC_TRANSPORT":
                return "Public Transport";

            case "TRAFFIC":
                return "Traffic Management";

            case "PUBLIC_TOILETS":
                return "Public Toilet Maintenance";

            case "PARKS":
                return "Parks & Horticulture";

            case "ANIMAL_CONTROL":
                return "Animal Control";

            case "ENVIRONMENT":
                return "Environment Department";

            case "HOUSING":
                return "Housing Department";

            case "DISABILITY_ACCESS":
                return "Accessibility Services";

            case "GOVERNMENT_SERVICES":
                return "Municipal Services";

            case "OTHER":
                return "General Grievance Cell";

            default:
                return "General Grievance Cell";
        }
    }

        // Get all grievances
    @GetMapping("/grievances")
    public List<Grievance> getAllGrievances() {

        return grievanceRepository.findAll();
    }

    // Get grievance by ID
    @GetMapping("/grievances/{id}")
    public Optional<Grievance> getGrievanceById(
            @PathVariable int id) {

        return grievanceRepository.findById(id);
    }

    // Get grievances by location
    @GetMapping("/grievances/location/{location}")
    public List<Grievance> getGrievancesByLocation(
            @PathVariable String location) {

        return grievanceRepository.findByLocationIgnoreCase(location);
    }

    // Get grievances by status
    @GetMapping("/grievances/status/{status}")
    public List<Grievance> getGrievancesByStatus(
            @PathVariable String status) {

        return grievanceRepository.findByStatusIgnoreCase(status);
    }

    // Update grievance status and optionally upload resolution evidence
    @PutMapping(
            value = "/grievances/{id}/status",
            consumes = {
                    MediaType.MULTIPART_FORM_DATA_VALUE,
                    MediaType.APPLICATION_FORM_URLENCODED_VALUE
            }
    )
    public String updateStatus(
            @PathVariable int id,
            @RequestParam String status,
            @RequestParam(value = "resolutionEvidence", required = false)
            MultipartFile resolutionEvidence) {

        // Find grievance
        Grievance grievance = grievanceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Grievance not found with ID: " + id
                ));

        // Upload resolution evidence if provided
        if (resolutionEvidence != null
                && !resolutionEvidence.isEmpty()) {

            try {

                String savedName =
                        saveResolutionEvidenceFile(resolutionEvidence);

                grievance.setAfterEvidence("FILE:" + savedName);

            } catch (IllegalArgumentException ex) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        ex.getMessage()
                );

            } catch (IOException ex) {

                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Unable to save resolution evidence.",
                        ex
                );
            }
        }

        // Resolution evidence is mandatory for resolved grievances
        if ("Resolved".equalsIgnoreCase(status)) {

            if (grievance.getAfterEvidence() == null
                    || grievance.getAfterEvidence().trim().isEmpty()) {

                return "Cannot mark grievance as Resolved. "
                        + "Resolution evidence is required.";
            }

            grievance.setResolvedAt(LocalDateTime.now());

        } else {

            grievance.setResolvedAt(null);
        }

        // Update status
        grievance.setStatus(status);

        grievanceRepository.save(grievance);

        return "Grievance status updated successfully to: " + status;
    }

    // Save resolution evidence
    private String saveResolutionEvidenceFile(
            MultipartFile file) throws IOException {

        if (file == null || file.isEmpty()) {

            throw new IllegalArgumentException(
                    "Resolution evidence file is required."
            );
        }

        String originalName = file.getOriginalFilename();

        if (originalName == null
                || !originalName.contains(".")) {

            throw new IllegalArgumentException(
                    "Invalid resolution evidence filename."
            );
        }

        String extension = originalName.substring(
                originalName.lastIndexOf('.') + 1
        ).toLowerCase();

        // Allowed file types
        if (!List.of("jpg", "jpeg", "png", "pdf")
                .contains(extension)) {

            throw new IllegalArgumentException(
                    "Only JPG, JPEG, PNG and PDF files are allowed."
            );
        }

        // Maximum file size: 10 MB
        if (file.getSize() > 10L * 1024 * 1024) {

            throw new IllegalArgumentException(
                    "Resolution evidence must not exceed 10 MB."
            );
        }

        // Generate unique filename
        String generatedName =
                UUID.randomUUID() + "." + extension;

        // Create upload directory
        Path directory =
                Paths.get("uploads", "resolution-evidence");

        Files.createDirectories(directory);

        // Save file
        Path destination =
                directory.resolve(generatedName);

        Files.copy(
                file.getInputStream(),
                destination,
                StandardCopyOption.REPLACE_EXISTING
        );

        return generatedName;
    }

    // View citizen evidence
    @GetMapping("/evidence/{filename:.+}")
    public ResponseEntity<byte[]> viewCitizenEvidence(
            @PathVariable String filename) throws IOException {

        return readUploadedEvidence(
                "evidence",
                filename
        );
    }

    // View resolution evidence
    @GetMapping("/resolution-evidence/{filename:.+}")
    public ResponseEntity<byte[]> viewResolutionEvidence(
            @PathVariable String filename) throws IOException {

        return readUploadedEvidence(
                "resolution-evidence",
                filename
        );
    }

    // Read uploaded evidence safely
    private ResponseEntity<byte[]> readUploadedEvidence(
            String folder,
            String filename) throws IOException {

        // Prevent invalid folder names and path traversal
        if (!List.of(
                "evidence",
                "resolution-evidence"
        ).contains(folder)
                || filename == null
                || filename.contains("/")
                || filename.contains("\\")
                || filename.contains("..")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid evidence file path."
            );
        }

        // Upload directory
        Path base = Paths.get(
                System.getProperty("user.dir"),
                "uploads",
                folder
        ).toAbsolutePath().normalize();

        // Requested file
        Path file = base.resolve(filename).normalize();

        // Check file validity
        if (!file.startsWith(base)
                || !Files.exists(file)
                || !Files.isRegularFile(file)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Evidence file not found: " + filename
            );
        }

        // Detect content type
        String contentType =
                Files.probeContentType(file);

        if (contentType == null) {

            contentType =
                    "application/octet-stream";
        }

        // Return evidence
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + filename + "\""
                )
                .contentType(
                        MediaType.parseMediaType(contentType)
                )
                .body(
                        Files.readAllBytes(file)
                );
    }

    // Add resolution evidence as text
    @PutMapping("/grievances/{id}/resolution-evidence")
    public String addResolutionEvidence(
            @PathVariable int id,
            @RequestParam String afterEvidence) {

        Optional<Grievance> optionalGrievance =
                grievanceRepository.findById(id);

        if (optionalGrievance.isEmpty()) {

            return "Grievance not found with ID: " + id;
        }

        Grievance grievance =
                optionalGrievance.get();

        grievance.setAfterEvidence(afterEvidence);

        grievanceRepository.save(grievance);

        return "Resolution evidence added successfully for grievance ID: "
                + id;
    }

    // Verify grievance
    @PutMapping("/grievances/{id}/verify")
    public String verifyGrievance(
            @PathVariable int id,
            @RequestParam String verificationStatus,
            @RequestParam(required = false) String verificationComment) {

        Grievance grievance = grievanceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Grievance not found with ID: " + id
                ));

        grievance.setVerificationStatus(verificationStatus);
        grievance.setVerificationComment(verificationComment);
        grievance.setVerifiedAt(LocalDateTime.now());

        // If verification is rejected
        if ("Rejected".equalsIgnoreCase(verificationStatus)) {

            grievance.setStatus("In Progress");
            grievance.setResolvedAt(null);
        }

        grievanceRepository.save(grievance);

        return "Grievance verification recorded successfully";
    }

    // Get grievances submitted by a user
    @GetMapping("/grievances/user/{userId}")
    public List<Grievance> getGrievancesByUser(
            @PathVariable Integer userId) {

        return grievanceRepository.findByUserId(userId);
    }

    // Get grievances by department
    @GetMapping("/grievances/department/{department}")
    public List<Grievance> getGrievancesByDepartment(
            @PathVariable String department) {

        return grievanceRepository.findByDepartmentIgnoreCase(department);
    }

    // Location intelligence
    @GetMapping("/location-intelligence/{location}")
    public LocationIntelligenceService.LocationInsight
            getLocationIntelligence(
                    @PathVariable String location) {

        return locationIntelligenceService.analyzeLocation(location);
    }

    // AI resolution verification
    @PostMapping("/grievances/{id}/ai-verify-resolution")
    public AIResolutionVerificationService.VerificationResult
            verifyResolutionWithAI(@PathVariable int id) {

        Optional<Grievance> optionalGrievance =
                grievanceRepository.findById(id);

        if (optionalGrievance.isEmpty()) {

            return new AIResolutionVerificationService.VerificationResult(
                    false,
                    0,
                    "Grievance not found with ID: " + id
            );
        }

        Grievance grievance = optionalGrievance.get();

        // Read resolution evidence
        String resolutionText = grievance.getAfterEvidence();

        // FILE: contains a filename, not actual resolution text
        if (resolutionText != null
                && resolutionText.startsWith("FILE:")) {

            resolutionText = null;
        }

        // AI verification
        return aiResolutionVerificationService.verifyResolution(
                grievance.getGrievance(),
                resolutionText
        );
    }

    // Predict SLA risk
    @GetMapping("/grievances/{id}/sla-risk")
    public SLARiskPredictionService.SLARiskResult
            predictSLARisk(@PathVariable int id) {

        Optional<Grievance> optionalGrievance =
                grievanceRepository.findById(id);

        if (optionalGrievance.isEmpty()) {

            return new SLARiskPredictionService.SLARiskResult(
                    "UNKNOWN",
                    0,
                    "Grievance not found with ID: " + id
            );
        }

        Grievance grievance = optionalGrievance.get();

        return slaRiskPredictionService.predictRisk(grievance);
    }

    // Test SLA expiry
    @PutMapping("/grievances/{id}/test-expire-sla")
    public String testExpireSla(@PathVariable int id) {

        Optional<Grievance> optionalGrievance =
                grievanceRepository.findById(id);

        if (optionalGrievance.isEmpty()) {

            return "Grievance not found with ID: " + id;
        }

        Grievance grievance = optionalGrievance.get();

        // Set SLA deadline to the past for testing
        grievance.setSlaDeadline(
                LocalDateTime.now().minusHours(1)
        );

        grievanceRepository.save(grievance);

        return "Test SLA deadline set to the past for grievance ID: "
                + id;
    }

    // Community analytics
    @GetMapping("/community-analytics/{location}")
    public CommunityAnalyticsService.CommunityAnalytics
            getCommunityAnalytics(
                    @PathVariable String location) {

        return communityAnalyticsService.analyzeCommunity(location);
    }
}