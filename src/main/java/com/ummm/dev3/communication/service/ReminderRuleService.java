package com.ummm.dev3.communication.service;

import com.ummm.dev3.communication.dto.ReminderRuleDto;
import com.ummm.dev3.communication.entity.ReminderRule;
import com.ummm.dev3.communication.repository.ReminderRuleRepository;
import com.ummm.dev5.audit.api.AuditApi;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Reads and changes reminder waiting periods. Called by ReminderRuleController (FR-COM-02). */
@Service
public class ReminderRuleService {

    private final ReminderRuleRepository rules;
    private final AuditApi auditApi;

    public ReminderRuleService(ReminderRuleRepository rules, AuditApi auditApi) {
        this.rules = rules;
        this.auditApi = auditApi;
    }

    public List<ReminderRuleDto> list() {
        return rules.findAll(Sort.by("code")).stream()
                .map(r -> new ReminderRuleDto(r.getCode(), r.getWaitingDays(), r.isEnabled()))
                .toList();
    }

    @Transactional
    public List<ReminderRuleDto> update(List<ReminderRuleDto> changes, String actor) {
        for (ReminderRuleDto change : changes) {
            if (change.code() == null || change.waitingDays() < 1 || change.waitingDays() > 365) {
                throw new IllegalArgumentException("Waiting days must be between 1 and 365.");
            }
            ReminderRule rule = rules.findById(change.code())
                    .orElseThrow(() -> new IllegalArgumentException("Unknown reminder rule: " + change.code()));
            rule.change(change.waitingDays(), change.enabled());
            rules.save(rule);
            auditApi.log(actor, "REMINDER_RULE_UPDATED", "REMINDER_RULE", change.code(),
                    "days=" + change.waitingDays() + ", enabled=" + change.enabled());
        }
        return list();
    }
}
