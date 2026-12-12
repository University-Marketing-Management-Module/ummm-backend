package com.ummm.dev5.routing.enums;

/** State of a shared-contact flag. Saved in enquiry_flag.status. ENQ-11. */
public enum FlagStatus {
    OPEN,           // waiting for the Marketing Head to review
    KEPT_SEPARATE,  // reviewed: the two enquiries stay separate
    LINKED          // reviewed: the two enquiries are linked
}