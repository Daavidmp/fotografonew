package com.photographynow.corrections.infrastructure.adapter.in.web;

import com.photographynow.corrections.application.CorrectionView;
import com.photographynow.corrections.application.PhotoLink;
import com.photographynow.corrections.domain.Correction;
import com.photographynow.corrections.domain.CorrectionStatus;
import com.photographynow.corrections.domain.Crop;
import com.photographynow.corrections.domain.Mark;
import com.photographynow.corrections.domain.Suggestion;
import com.photographynow.corrections.domain.Topic;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Una corrección completa. {@code photo} es {@code null} si la alumna borró la foto después de pedirla;
 * {@code suggestions} y {@code crop} solo traen datos cuando el corrector ya la ha completado.
 */
record CorrectionResponse(String id, String photoId, String studentId, String correctorId, CorrectionStatus status,
                          List<Topic> topics, List<MarkResponse> marks, String note,
                          Instant requestedAt, Instant acceptedAt, Instant completedAt,
                          List<SuggestionResponse> suggestions, CropResponse crop, PhotoLinkResponse photo) {

    record MarkResponse(int number, double x, double y) {
    }

    record SuggestionResponse(int position, String title, String detail, Double x, Double y) {
    }

    record CropResponse(double x, double y, double width, double height) {
    }

    record PhotoLinkResponse(String url, Instant expiresAt) {
    }

    static CorrectionResponse from(Correction c) {
        return from(c, null);
    }

    static CorrectionResponse from(CorrectionView view) {
        return from(view.correction(), view.photo().orElse(null));
    }

    private static CorrectionResponse from(Correction c, PhotoLink link) {
        List<MarkResponse> marks = new ArrayList<>();
        for (int i = 0; i < c.marks().size(); i++) {
            Mark m = c.marks().get(i);
            marks.add(new MarkResponse(i + 1, m.x(), m.y()));
        }
        List<SuggestionResponse> suggestions = new ArrayList<>();
        for (int i = 0; i < c.suggestions().size(); i++) {
            Suggestion s = c.suggestions().get(i);
            Mark at = s.location();
            suggestions.add(new SuggestionResponse(i + 1, s.title(), s.detail(), at == null ? null : at.x(), at == null ? null : at.y()));
        }
        Crop crop = c.crop();
        return new CorrectionResponse(c.id().toString(), c.photoId().toString(), c.studentId().toString(),
                c.correctorId() == null ? null : c.correctorId().toString(), c.status(),
                c.topics().stream().sorted().toList(), marks, c.note(), c.requestedAt(), c.acceptedAt(), c.completedAt(),
                suggestions, crop == null ? null : new CropResponse(crop.x(), crop.y(), crop.width(), crop.height()),
                link == null ? null : new PhotoLinkResponse(link.url(), link.expiresAt()));
    }
}
