package com.rupeek.maidbooking.controller.request;

import com.rupeek.maidbooking.domain.enums.Gender;
import com.rupeek.maidbooking.domain.model.*;
import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.*;

public record MaidRequest(@NotBlank String name, @NotBlank String locality,
                          @NotEmpty Set<@NotBlank String> skills,
                          @NotNull @DecimalMin(value = "0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
                          @NotNull @DecimalMin("0") @DecimalMax("5") Double rating,
                          @NotNull Gender gender,
                          @NotEmpty List<@NotNull @Valid AvailabilityWindow> availability) {}
