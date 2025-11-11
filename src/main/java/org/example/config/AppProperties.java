package org.example.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private String name;
    private String regNo;
    private String email;
    private String generateUrl;
    private String question1Link;
    private String question2Link;
    private boolean tryFetchQuestion;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRegNo() { return regNo; }
    public void setRegNo(String regNo) { this.regNo = regNo; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getGenerateUrl() { return generateUrl; }
    public void setGenerateUrl(String generateUrl) { this.generateUrl = generateUrl; }
    public String getQuestion1Link() { return question1Link; }
    public void setQuestion1Link(String question1Link) { this.question1Link = question1Link; }
    public String getQuestion2Link() { return question2Link; }
    public void setQuestion2Link(String question2Link) { this.question2Link = question2Link; }
    public boolean isTryFetchQuestion() { return tryFetchQuestion; }
    public void setTryFetchQuestion(boolean tryFetchQuestion) { this.tryFetchQuestion = tryFetchQuestion; }
}
