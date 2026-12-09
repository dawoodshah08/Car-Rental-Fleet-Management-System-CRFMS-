package com.driveeasy.crfms.feedback;

import com.driveeasy.crfms.security.UserPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    public record SubmitFeedbackRequest(Long rentalId, int rating, String comment, boolean complaint) {}
    public record ResolveRequest(ComplaintStatus status, String resolution) {}

    @GetMapping
    @PreAuthorize("hasAnyRole('BRANCH_STAFF', 'FLEET_MANAGER', 'ADMIN')")
    public List<Feedback> getAllFeedback() {
        return feedbackService.getAllFeedback();
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<Feedback> getMyFeedback(@AuthenticationPrincipal UserPrincipal principal) {
        return feedbackService.getCustomerFeedback(principal.getId());
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public Feedback submit(@AuthenticationPrincipal UserPrincipal principal,
                           @RequestBody SubmitFeedbackRequest req) {
        return feedbackService.submitFeedback(principal.getId(), req.rentalId(),
                req.rating(), req.comment(), req.complaint());
    }

    @PatchMapping("/{id}/resolve")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF', 'ADMIN')")
    public Feedback resolve(@PathVariable Long id, @RequestBody ResolveRequest req) {
        return feedbackService.resolveComplaint(id, req.status(), req.resolution());
    }
}
