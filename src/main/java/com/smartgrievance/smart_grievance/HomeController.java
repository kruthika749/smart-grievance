
package com.smartgrievance.smart_grievance;

import com.smartgrievance.smart_grievance.ml.CategoryService;
import com.smartgrievance.smart_grievance.ml.PriorityService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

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
    private final AIResolutionVerificationService
            aiResolutionVerificationService;
    private final SLARiskPredictionService
            slaRiskPredictionService;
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
        this.aiResolutionVerificationService =
                aiResolutionVerificationService;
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
            @RequestParam Integer userId) {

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

        // ML-based priority prediction with emergency safety override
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

    // SLA calculation based on priority
    private int getSlaHours(String priority) {

        switch (priority) {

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

    // Department assignment based on category
    private String getDepartment(String category) {

        switch (category) {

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

    // Update grievance status
    @PutMapping("/grievances/{id}/status")
    public String updateStatus(
            @PathVariable int id,
            @RequestParam String status) {

        Optional<Grievance> optionalGrievance =
                grievanceRepository.findById(id);

        if (optionalGrievance.isEmpty()) {
            return "Grievance not found with ID: " + id;
        }

        Grievance grievance = optionalGrievance.get();

        if ("Resolved".equalsIgnoreCase(status)) {

            if (grievance.getAfterEvidence() == null ||
                    grievance.getAfterEvidence().trim().isEmpty()) {

                return "Cannot mark grievance as Resolved. "
                        + "Resolution evidence is required.";
            }

            grievance.setResolvedAt(LocalDateTime.now());

        } else {

            grievance.setResolvedAt(null);
        }

        grievance.setStatus(status);

        grievanceRepository.save(grievance);

        return "Grievance status updated successfully to: "
                + status;
    }

    // Add resolution evidence
    @PutMapping("/grievances/{id}/resolution-evidence")
    public String addResolutionEvidence(
            @PathVariable int id,
            @RequestParam String afterEvidence) {

        Optional<Grievance> optionalGrievance =
                grievanceRepository.findById(id);

        if (optionalGrievance.isEmpty()) {
            return "Grievance not found with ID: " + id;
        }

        Grievance grievance = optionalGrievance.get();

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

        Grievance grievance =
                grievanceRepository.findById(id)
                        .orElseThrow(
                                () -> new RuntimeException(
                                        "Grievance not found"
                                )
                        );

        grievance.setVerificationStatus(verificationStatus);
        grievance.setVerificationComment(verificationComment);
        grievance.setVerifiedAt(LocalDateTime.now());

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

        return aiResolutionVerificationService.verifyResolution(
                grievance.getGrievance(),
                grievance.getAfterEvidence()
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

        return slaRiskPredictionService.predictRisk(
                optionalGrievance.get()
        );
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
