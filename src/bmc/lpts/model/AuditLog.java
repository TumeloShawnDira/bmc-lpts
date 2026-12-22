package bmc.lpts.model;

import java.sql.Timestamp;

/**
 * One row in the audit_log table.
 *
 * The audit log is how the system answers the "who did what, when?"
 * question - which is the single biggest data-integrity improvement
 * we can make over a paper-based BMC procurement workflow.
 */
public class AuditLog {

    private long      auditId;
    private Integer   userId;     // nullable for system-generated rows
    private String    username;
    private String    action;     // e.g. LIVESTOCK_ADD, PAYMENT_PROCESS
    private String    entity;     // e.g. LIVESTOCK, PAYMENT
    private String    entityId;
    private String    details;
    private Timestamp createdAt;

    public long      getAuditId()      { return auditId; }
    public void      setAuditId(long v){ this.auditId = v; }
    public Integer   getUserId()       { return userId; }
    public void      setUserId(Integer v){ this.userId = v; }
    public String    getUsername()     { return username; }
    public void      setUsername(String v){ this.username = v; }
    public String    getAction()       { return action; }
    public void      setAction(String v){ this.action = v; }
    public String    getEntity()       { return entity; }
    public void      setEntity(String v){ this.entity = v; }
    public String    getEntityId()     { return entityId; }
    public void      setEntityId(String v){ this.entityId = v; }
    public String    getDetails()      { return details; }
    public void      setDetails(String v){ this.details = v; }
    public Timestamp getCreatedAt()    { return createdAt; }
    public void      setCreatedAt(Timestamp v){ this.createdAt = v; }
}
