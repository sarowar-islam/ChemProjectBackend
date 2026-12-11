package com.yunus.research.dto;

import com.yunus.research.entity.SocialLink;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateMemberRequest {
    private String username;
    private String name;
    private String email;
    private String password;
    private String securityCode;
    private String phone;
    private String whatsapp;
    private String telegram;
    private String position;
    private String title;
    private String researchArea;
    private String bio;
    private String photoUrl;
    private String googleScholarLink;
    private List<SocialLink> socialLinks;
    private List<String> expertise;
    private String joinedDate;
}
