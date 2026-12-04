package com.mongsang.wallet.dto;

import java.time.LocalDate;

public record AttendanceResponse(LocalDate attendDate, int reward, int balance) {}
