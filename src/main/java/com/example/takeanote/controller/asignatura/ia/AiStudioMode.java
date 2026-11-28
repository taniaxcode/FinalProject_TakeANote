package com.example.takeanote.controller.asignatura.ia;

public enum AiStudioMode {

    SUMMARY(
            "SUMMARY",
            "R",
            "subjects.ai.mode.audioSummary",
            "subjects.ai.generate.audioSummary",
            "subjects.ai.result.prompt.audioSummary"
    ),

    PRESENTATION(
            "PRESENTATION",
            "P",
            "subjects.ai.mode.presentation",
            "subjects.ai.generate.presentation",
            "subjects.ai.result.prompt.presentation"
    ),

    MIND_MAP(
            "MIND_MAP",
            "M",
            "subjects.ai.mode.mindMap",
            "subjects.ai.generate.mindMap",
            "subjects.ai.result.prompt.mindMap"
    ),

    FLASHCARDS(
            "FLASHCARDS",
            "T",
            "subjects.ai.mode.flashcards",
            "subjects.ai.generate.flashcards",
            "subjects.ai.result.prompt.flashcards"
    ),

    QUIZ(
            "QUIZ",
            "?",
            "subjects.ai.mode.quiz",
            "subjects.ai.generate.quiz",
            "subjects.ai.result.prompt.quiz"
    );

    public final String id;
    public final String icon;
    public final String titleKey;
    public final String buttonKey;
    public final String resultPromptKey;

    AiStudioMode(
            String id,
            String icon,
            String titleKey,
            String buttonKey,
            String resultPromptKey
    ) {
        this.id = id;
        this.icon = icon;
        this.titleKey = titleKey;
        this.buttonKey = buttonKey;
        this.resultPromptKey = resultPromptKey;
    }
}