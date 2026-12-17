package br.com.upply.ai;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

final class Dtos {
    private Dtos() {}

    record ChatMessage(
        @NotNull @Pattern(regexp = "user|assistant") String role,
        @NotBlank @Size(max = 2000) String content) {}

    record ChatRequest(
        @NotEmpty @Size(max = 20) List<@NotNull @Valid ChatMessage> messages,
        @Size(max = 1500) String profileSummary) {}

    record ChatReply(String reply) {}

    record ResumeRequest(@NotNull JsonNode resume, @Size(max = 4000) String jobDescription) {}

    record ResumeAnalysis(String summary, List<String> strengths, List<String> improvements, List<String> suggestions) {
        ResumeAnalysis {
            summary = summary == null ? "" : summary;
            strengths = strengths == null ? List.of() : strengths;
            improvements = improvements == null ? List.of() : improvements;
            suggestions = suggestions == null ? List.of() : suggestions;
        }
    }

    record InterviewRequest(
        @NotBlank @Size(max = 500) String question,
        @NotBlank @Size(max = 3000) String answer,
        @Size(max = 80) String interviewType) {}

    record InterviewFeedback(List<String> strengths, List<String> improvements, String exampleAnswer) {
        InterviewFeedback {
            strengths = strengths == null ? List.of() : strengths;
            improvements = improvements == null ? List.of() : improvements;
            exampleAnswer = exampleAnswer == null ? "" : exampleAnswer;
        }
    }

    record MessageRequest(
        @NotNull @Pattern(regexp = "candidatura|agradecimento|follow-up|apresentacao|outro") String kind,
        @NotBlank @Size(max = 2000) String context,
        @Size(max = 3000) String draft) {}

    record MessageResult(String text) {
        MessageResult {
            text = text == null ? "" : text;
        }
    }

    record GlossaryRequest(@NotBlank @Size(max = 80) String term) {}

    record GlossaryResult(String explanation, String example) {
        GlossaryResult {
            explanation = explanation == null ? "" : explanation;
            example = example == null ? "" : example;
        }
    }

    record TtsRequest(@NotBlank @Size(max = 1200) String text) {}
}
