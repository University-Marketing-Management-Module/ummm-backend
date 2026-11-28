package com.ummm.shared.api;
import java.time.Instant;
import java.util.List;
/** Implemented by enquiry (Dev2), lead (Dev3), application (Dev4). Called ONLY by Dev1's retention job. */
public interface RetentionApi {
  List<String> findInactive(Instant cutoff);
  String export(String id);
  void delete(String id);
  void restore(String payload);
}
