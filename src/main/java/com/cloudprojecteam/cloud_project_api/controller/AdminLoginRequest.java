package com.cloudprojecteam.cloud_project_api.controller;

import jakarta.validation.constraints.NotBlank;

public record AdminLoginRequest(@NotBlank String idToken) {
}
