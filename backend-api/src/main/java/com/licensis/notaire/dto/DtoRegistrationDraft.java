package com.licensis.notaire.dto;

import java.math.BigDecimal;

import java.time.LocalDate;

public class DtoRegistrationDraft {

    private Integer idRegistrationDraft;
    private int number;
    private BigDecimal operationPrice;
    private String status;
    private LocalDate dateGeneration;
    private LocalDate dateSubmission;
    private String registryEntryNumber;
    private LocalDate dateReception;
    private String finalRegistrationNumber;
    private String registryNotes;
    private LocalDate dateCorrection;
    private Integer idDeed;

    public DtoRegistrationDraft() {
    }

    public DtoRegistrationDraft(Integer idRegistrationDraft, int number, BigDecimal operationPrice, String status,
            LocalDate dateGeneration, LocalDate dateSubmission, String registryEntryNumber, LocalDate dateReception,
            String finalRegistrationNumber, String registryNotes, LocalDate dateCorrection,
            Integer idDeed) {
        this.idRegistrationDraft = idRegistrationDraft;
        this.number = number;
        this.operationPrice = operationPrice;
        this.status = status;
        this.dateGeneration = dateGeneration;
        this.dateSubmission = dateSubmission;
        this.registryEntryNumber = registryEntryNumber;
        this.dateReception = dateReception;
        this.finalRegistrationNumber = finalRegistrationNumber;
        this.registryNotes = registryNotes;
        this.dateCorrection = dateCorrection;
        this.idDeed = idDeed;
    }

    public Integer getIdRegistrationDraft() {
        return idRegistrationDraft;
    }

    public void setIdRegistrationDraft(Integer idRegistrationDraft) {
        this.idRegistrationDraft = idRegistrationDraft;
    }

    public int getNumber() {
        return number;
    }

    public void setNumber(int number) {
        this.number = number;
    }

    public BigDecimal getOperationPrice() {
        return operationPrice;
    }

    public void setOperationPrice(BigDecimal operationPrice) {
        this.operationPrice = operationPrice;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getDateGeneration() {
        return dateGeneration;
    }

    public void setDateGeneration(LocalDate dateGeneration) {
        this.dateGeneration = dateGeneration;
    }

    public LocalDate getDateSubmission() {
        return dateSubmission;
    }

    public void setDateSubmission(LocalDate dateSubmission) {
        this.dateSubmission = dateSubmission;
    }

    public String getRegistryEntryNumber() {
        return registryEntryNumber;
    }

    public void setRegistryEntryNumber(String registryEntryNumber) {
        this.registryEntryNumber = registryEntryNumber;
    }

    public LocalDate getDateReception() {
        return dateReception;
    }

    public void setDateReception(LocalDate dateReception) {
        this.dateReception = dateReception;
    }

    public String getFinalRegistrationNumber() {
        return finalRegistrationNumber;
    }

    public void setFinalRegistrationNumber(String finalRegistrationNumber) {
        this.finalRegistrationNumber = finalRegistrationNumber;
    }

    public String getRegistryNotes() {
        return registryNotes;
    }

    public void setRegistryNotes(String registryNotes) {
        this.registryNotes = registryNotes;
    }

    public LocalDate getDateCorrection() {
        return dateCorrection;
    }

    public void setDateCorrection(LocalDate dateCorrection) {
        this.dateCorrection = dateCorrection;
    }

    public Integer getIdDeed() {
        return idDeed;
    }

    public void setIdDeed(Integer idDeed) {
        this.idDeed = idDeed;
    }
}
