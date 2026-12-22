package com.example.racetransport.horse;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.racetransport.common.exception.BadRequestException;
import com.example.racetransport.horse.entity.Horse;
import com.example.racetransport.horse.entity.StallType;
import com.example.racetransport.horse.service.StallRecommender;
import com.example.racetransport.horse.service.StallRecommender.Need;
import com.example.racetransport.support.TestData;
import com.example.racetransport.user.entity.Role;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Gợi ý và kiểm tra kích thước chuồng theo chiều cao/cân nặng. */
class StallRecommenderTest {

    private static StallType stall(long id, String code, int width) {
        StallType s = TestData.stall(id, code, "0");
        s.setWidthCm(width);
        return s;
    }

    private final List<StallType> stalls = List.of(stall(1, "STANDARD", 75), stall(2, "WIDE", 105), stall(3, "BOX", 150));

    @Test
    void typicalThoroughbredFitsStandard() {
        Need n = StallRecommender.need(165, 520, false);
        assertTrue(n.requiredWidthCm() <= 75, "cần " + n.requiredWidthCm());
        assertEquals("STANDARD", StallRecommender.pick(stalls, n).getCode());
    }

    @Test
    void largeHorseNeedsWide() {
        Need n = StallRecommender.need(180, 750, false);
        assertTrue(n.requiredWidthCm() > 75 && n.requiredWidthCm() <= 105, "cần " + n.requiredWidthCm());
        assertEquals("WIDE", StallRecommender.pick(stalls, n).getCode());
    }

    @Test
    void veryLargeHorseNeedsBox() {
        Need n = StallRecommender.need(210, 1200, false);
        assertTrue(n.requiredWidthCm() > 105, "cần " + n.requiredWidthCm());
        assertEquals("BOX", StallRecommender.pick(stalls, n).getCode());
    }

    @Test
    void mareWithFoalAlwaysGetsWidestStall() {
        assertEquals("BOX", StallRecommender.pick(stalls, StallRecommender.need(155, 450, true)).getCode());
    }

    @Test
    void missingWeightIsEstimatedFromHeight() {
        Need n = StallRecommender.need(160, null, false);
        assertTrue(n.weightEstimated());
        assertTrue(n.weightKg() >= 400 && n.weightKg() <= 550, "ước lượng " + n.weightKg());
    }

    @Test
    void heavierHorseNeverNeedsSmallerStall() {
        int previous = 0;
        for (int w = 400; w <= 800; w += 50) {
            int required = StallRecommender.need(170, w, false).requiredWidthCm();
            assertTrue(required >= previous);
            previous = required;
        }
    }

    @Test
    void rangesAreValidated() {
        assertThrows(BadRequestException.class, () -> StallRecommender.validateBody(99, null));
        assertThrows(BadRequestException.class, () -> StallRecommender.validateBody(221, null));
        assertThrows(BadRequestException.class, () -> StallRecommender.validateBody(160, 149));
        assertThrows(BadRequestException.class, () -> StallRecommender.validateBody(160, 1201));
        assertDoesNotThrow(() -> StallRecommender.validateBody(null, null));
        assertDoesNotThrow(() -> StallRecommender.validateBody(160, 500));
    }

    @Test
    void implausibleHeightWeightCombinationIsRejected() {
        BadRequestException low = assertThrows(BadRequestException.class, () -> StallRecommender.validateBody(200, 300));
        assertTrue(low.getMessage().contains("quá thấp"));
        BadRequestException high = assertThrows(BadRequestException.class, () -> StallRecommender.validateBody(110, 900));
        assertTrue(high.getMessage().contains("quá cao"));
    }

    @Test
    void requestRejectsStallThatIsTooNarrow() {
        Horse h = TestData.horse(1, TestData.user(1, Role.CUSTOMER, "A"), "Big Boy");
        h.setHeightCm(182);
        h.setWeightKg(800);
        BadRequestException e = assertThrows(BadRequestException.class, () -> StallRecommender.requireFits(h, stalls.get(0)));
        assertTrue(e.getMessage().contains("quá chật"));
        assertDoesNotThrow(() -> StallRecommender.requireFits(h, stalls.get(1)));
        assertDoesNotThrow(() -> StallRecommender.requireFits(h, stalls.get(2)));
    }

    @Test
    void legacyHorseWithoutWeightIsNotBlocked() {
        Horse h = TestData.horse(2, TestData.user(1, Role.CUSTOMER, "A"), "Old Record");
        h.setHeightCm(190);
        assertDoesNotThrow(() -> StallRecommender.requireFits(h, stalls.get(0)));
    }
}
