package org.example.axiotechxleavehub.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Getter
@RequiredArgsConstructor
public enum Department {

    ENGINEERING(List.of(
            "Associate Software Engineer",
            "Software Engineer",
            "Software Developer",
            "Senior Software Engineer",
            "Tech Lead",
            "Manager",
            "Senior Manager",
            "Director",
            "Senior Director",
            "CEO",
            "CTO"
    )),

    MARKETING(List.of(
            "Marketing Associate",
            "Marketing Executive",
            "Marketing Manager",
            "Senior Marketing Manager",
            "Marketing Director"
    )),

    HUMAN_RESOURCES(List.of(
            "HR Associate",
            "HR Executive",
            "HR Manager",
            "Senior HR Manager",
            "HR Director"
    )),

    FINANCE(List.of(
            "Accountant",
            "Financial Analyst",
            "Finance Manager",
            "Finance Director",
            "CFO"
    )),

    OPERATIONS(List.of(
            "Operations Associate",
            "Operations Executive",
            "Operations Manager",
            "Operations Director"
    ));

    private final List<String> designations;
}