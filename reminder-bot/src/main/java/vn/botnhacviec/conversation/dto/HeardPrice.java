package vn.botnhacviec.conversation.dto;

import java.time.*;
import java.util.*;

/** Giá vừa nghe nhưng chưa ghi, để hiểu câu "mình cũng mua cái áo đó rồi". */
public record HeardPrice(String label, String amount) {}
