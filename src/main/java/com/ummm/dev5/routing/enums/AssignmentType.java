package com.ummm.dev5.routing.enums;

/** How an enquiry got its counsellor. Saved in assignment.assignment_type and assignment_history.change_type. RTE-01, RTE-03, RTE-14. */
public enum AssignmentType {
    AUTOMATIC,   // chosen by the system (fewest current enquiries)
    MANUAL       // chosen by the Marketing Head (T3, later)
}