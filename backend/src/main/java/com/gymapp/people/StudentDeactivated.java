package com.gymapp.people;

import java.util.UUID;

public record StudentDeactivated(
        UUID studentId,
        UUID actorId
) {
}
