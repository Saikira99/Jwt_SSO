package com.example.jwtsso.dto.project;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

@Schema(description = "Request body for adding a project member")
public record AddProjectMemberRequest(
        @NotNull
        @Schema(description = "User ID to add or update in the project", example = "d2a8b9a6-3c75-4d0f-92af-55f3f22e63b1")
        UUID userId,

        @NotNull
        @Schema(description = "Role name assigned to the user", example = "EDITOR")
        String roleName
) { }
