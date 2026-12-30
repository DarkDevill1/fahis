package com.darkdevill.fahis;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.darkdevill.fahis.obd.CodeDetail;

import org.junit.Test;

public class CodeDetailTest {

    @Test
    public void aKnownCodeCarriesEveryFieldTheAppShows() {
        CodeDetail.Detail detail = CodeDetail.forCode("p0301");
        assertTrue(detail.detailed);
        assertEquals("P0301", detail.code);
        assertTrue(detail.causesEn.size() >= 3);
        assertEquals(detail.causesEn.size(), detail.causesAr.size());
        assertEquals(detail.checkEn.size(), detail.checkAr.size());
        assertFalse(detail.safeToDrive);
        assertTrue(detail.costMinEgp > 0 && detail.costMaxEgp > detail.costMinEgp);
        assertTrue(detail.costRange().contains("estimate"));
        assertTrue(detail.videos.size() >= 1 && detail.videos.size() <= 3);
    }

    @Test
    public void everyVideoLinkIsAYouTubeSearchForThatCode() {
        for (String code : new String[] {"P0300", "P0171", "P0420", "U0100"}) {
            for (String url : CodeDetail.videosFor(code)) {
                assertTrue(url, url.startsWith("https://www.youtube.com/results?search_query="));
                assertTrue(url, url.contains(code));
                assertFalse(url, url.contains(" "));
            }
        }
    }

    @Test
    public void arabicTextIsAuthoredForEveryDetailedCode() {
        for (String code : new String[] {"P0300", "P0301", "P0302", "P0303", "P0304", "P0171", "P0172", "P0174",
                "P0420", "P0128", "P0335", "P0101", "P0100", "P0113", "P0117", "P0401", "P0442", "P0455",
                "P0500", "P0505", "P0562", "P0700", "U0100", "U0121"}) {
            CodeDetail.Detail detail = CodeDetail.forCode(code);
            assertTrue(code, detail.detailed);
            assertTrue(code, hasArabic(detail.driveAr));
            for (String cause : detail.causesAr) {
                assertTrue(code + " cause", hasArabic(cause));
            }
        }
    }

    @Test
    public void everyCodeInTheDecodeTableHasALongForm() {
        // If a code is explained on the codes screen it should also open into the
        // full explanation, otherwise the app promises more than it delivers.
        for (String code : new String[] {"P0100", "P0101", "P0113", "P0117", "P0128", "P0171", "P0172", "P0174",
                "P0300", "P0301", "P0302", "P0303", "P0304", "P0325", "P0335", "P0340", "P0401", "P0420",
                "P0442", "P0455", "P0500", "P0505", "P0562", "P0600", "P0700", "P0740", "C0035", "U0100", "U0121"}) {
            assertTrue("no long form for " + code, CodeDetail.hasDetail(code));
        }
    }

    @Test
    public void anUnlistedCodeFallsBackHonestly() {
        CodeDetail.Detail detail = CodeDetail.forCode("P1234");
        assertFalse(detail.detailed);
        assertTrue(detail.driveEn.toLowerCase().contains("depends"));
        assertEquals(0, detail.costMinEgp);
        assertEquals("not estimated", detail.costRange());
        assertTrue(detail.videos.size() >= 1);
    }

    private static boolean hasArabic(String text) {
        return text != null && text.chars().anyMatch(c -> c >= 0x0600 && c <= 0x06FF);
    }
}
