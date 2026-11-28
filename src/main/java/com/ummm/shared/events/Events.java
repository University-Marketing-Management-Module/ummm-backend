package com.ummm.shared.events;
/** Shared events. Publish with ApplicationEventPublisher, listen with @EventListener in your service/ package. */
public final class Events {
  public record EnquiryCreated(String refNo, String entryPath) {}
  public record EnquiryAssigned(String refNo, Long counsellorId) {}
  public record Reassigned(String refNo, Long oldCounsellorId, Long newCounsellorId) {}
  public record ApplicationSubmitted(Long applicationId, String refNo) {}
  public record DocumentRejected(Long applicationId, String refNo, Long documentId, String remarks) {}
  public record OfferIssued(Long applicationId, String refNo) {}
  public record PaymentPaid(Long applicationId, String refNo) {}
  public record StudentRegistered(Long applicationId, String refNo, String iitId) {}
  public record IitApiFailed(String endpoint, String reason) {}
  private Events() {}
}
