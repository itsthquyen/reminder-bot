package vn.botnhacviec.personalitem.dto;

import java.time.*;
import java.util.*;

public record PersonalItemOverview(LocalDate today,List<PersonalItemView> items,PersonalItemStats stats) {}
