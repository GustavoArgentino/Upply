package br.com.upply.opportunities;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

final class Dtos {
    private Dtos() {}

    record SearchRequest(
        @NotBlank @Size(min = 2, max = 120) String query,
        @Size(max = 80) String location,
        @Pattern(regexp = "apprenticeship|internship|full_time|part_time|any") String type,
        @Pattern(regexp = "remote|onsite|hybrid|any") String modality,
        @Size(max = 4000) @Pattern(regexp = "\\P{C}*") String cursor) {}

    /** modality: remote | hybrid | onsite | unknown. type: apprenticeship | internship | full_time | part_time | other. */
    record Job(String id, String title, String employer, String logo, String location, String type,
               String modality, String postedAt, String postedText, String applyUrl, String source, String snippet, String salary) {}

    record SearchResponse(List<Job> results, String nextCursor, boolean cached) {}

    record Status(boolean configured, Long remaining, Long limit) {}
}
