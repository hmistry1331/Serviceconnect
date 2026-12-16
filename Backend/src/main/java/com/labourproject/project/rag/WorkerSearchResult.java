package com.labourproject.project.rag;

import java.util.List;

public class WorkerSearchResult {

    private int workerId;
    private String workerName;
    private String category;
    private String city;
    private String experience;
    private double finalScore;      
    private double vectorScore;     
    private int keywordRank;        
    private List<String> matchedReviews;  
    private List<String> matchedJobs;     
    private String matchReason;     

    public WorkerSearchResult() {}
    
    public int getWorkerId() { return workerId; }
    public void setWorkerId(int workerId) {
        this.workerId = workerId;
    }

    public String getWorkerName() { return workerName; }
    public void setWorkerName(String workerName) {
        this.workerName = workerName;
    }

    public String getCategory() { return category; }
    public void setCategory(String category) {
        this.category = category;
    }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getExperience() { return experience; }
    public void setExperience(String experience) {
        this.experience = experience;
    }

    public double getFinalScore() { return finalScore; }
    public void setFinalScore(double finalScore) {
        this.finalScore = finalScore;
    }

    public double getVectorScore() { return vectorScore; }
    public void setVectorScore(double vectorScore) {
        this.vectorScore = vectorScore;
    }

    public int getKeywordRank() { return keywordRank; }
    public void setKeywordRank(int keywordRank) {
        this.keywordRank = keywordRank;
    }

    public List<String> getMatchedReviews() {
        return matchedReviews;
    }
    public void setMatchedReviews(
            List<String> matchedReviews) {
        this.matchedReviews = matchedReviews;
    }

    public List<String> getMatchedJobs() {
        return matchedJobs;
    }
    public void setMatchedJobs(List<String> matchedJobs) {
        this.matchedJobs = matchedJobs;
    }

    public String getMatchReason() { return matchReason; }
    public void setMatchReason(String matchReason) {
        this.matchReason = matchReason;
    }
}