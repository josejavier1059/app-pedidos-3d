package com.jose.tfg.service;

public class ShippoRateInfo {



    private String rateId;
    private String provider;
    private String service;
    private String amount;
    private String currency;
    private String estimatedDays;

    public ShippoRateInfo() {
    }



    public ShippoRateInfo(String rateId,String provider, String service, String amount, String currency,String estimatedDays) {
        this.rateId = rateId;
        this.provider = provider;
        this.service =service;
        this.amount = amount;
        this.currency= currency;
        this.estimatedDays = estimatedDays;

    }

    public String getRateId() {

        return rateId;
    }

    public void setRateId(String rateId) {

        this.rateId= rateId;

    }

    public String getProvider() {
        return provider;

    }

    public void setProvider(String provider) {

        this.provider=provider;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service= service;

    }

    public String getAmount() {
        return amount;
    }

    public void setAmount(String amount) {
        this.amount =amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency= currency;
    }


    public String getEstimatedDays() {
        return estimatedDays;
    }

    public void setEstimatedDays(String estimatedDays) {
        this.estimatedDays = estimatedDays;
    }



    public String textoBonito() {
        String dias = (estimatedDays == null || estimatedDays.isBlank()) ? "sin plazo" : estimatedDays + " días";
        return provider + " | " + service + " | " + amount + " " + currency + " | " + dias;
    }



    @Override
    public String toString() {

        return textoBonito();
        
    }
}