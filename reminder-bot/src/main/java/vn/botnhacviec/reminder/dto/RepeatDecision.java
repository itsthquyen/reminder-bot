package vn.botnhacviec.reminder.dto;

import java.time.*;
import java.util.*;

public record RepeatDecision(LocalDate birthday,boolean skip) {}
