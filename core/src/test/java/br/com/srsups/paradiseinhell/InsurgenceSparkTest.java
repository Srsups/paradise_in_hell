package br.com.srsups.paradiseinhell;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InsurgenceSparkTest {
    @Test void acquisitionUnlocksTheActionAndRepeatedPreparationDoesNotRefreshCooldown() {
        var spark=new InsurgenceSpark();
        assertFalse(spark.available());assertFalse(spark.ready());assertFalse(spark.tryActivate());
        spark.setUnlocked(true);assertTrue(spark.unlocked());assertTrue(spark.ready());
        assertTrue(spark.tryActivate());assertEquals(12,spark.cooldownRemaining());
        assertFalse(spark.tryActivate());spark.advance(3);spark.setUnlocked(true);
        assertEquals(9,spark.cooldownRemaining());assertFalse(spark.ready());
        spark.advance(9);assertTrue(spark.ready());
        spark.tryActivate();spark.setUnlocked(false);
        assertFalse(spark.unlocked());assertEquals(0,spark.cooldownRemaining());assertFalse(spark.tryActivate());
    }

    @Test void checkpointRoundTripPreservesARealSpentCooldownWithoutTargetOrPresentationState() {
        var original=new InsurgenceSpark();original.setUnlocked(true);original.tryActivate();original.advance(4.25f);
        JsonValue saved=original.checkpointState();
        assertEquals(3,saved.size);
        var restored=new InsurgenceSpark();restored.restoreCheckpointState(saved);
        assertTrue(restored.unlocked());assertEquals(7.75f,restored.cooldownRemaining());
        restored.setUnlocked(true);assertEquals(7.75f,restored.cooldownRemaining());
        restored.advance(20);assertTrue(restored.ready());
    }

    @Test void malformedCheckpointCannotChangeTheExistingCooldown() {
        var spark=new InsurgenceSpark();spark.setUnlocked(true);spark.tryActivate();spark.advance(2);
        for(String text:new String[]{
            "{\"version\":1,\"unlocked\":false,\"cooldown\":1}",
            "{\"version\":1,\"unlocked\":true,\"cooldown\":12.01}",
            "{\"version\":1,\"unlocked\":true,\"cooldown\":-1}",
            "{\"version\":1,\"unlocked\":true,\"cooldown\":0,\"target\":123}",
            "{\"version\":1,\"unlocked\":true,\"cooldown\":0,\"cooldown\":1}"
        }) {
            assertThrows(IllegalArgumentException.class,()->spark.restoreCheckpointState(new JsonReader().parse(text)));
            assertTrue(spark.unlocked());assertEquals(10,spark.cooldownRemaining());
        }
    }

    @Test void futureSchemasRemainDistinguishableBeforeTheirNewFieldsAreValidated() {
        var spark=new InsurgenceSpark();
        assertThrows(InsurgenceSpark.UnsupportedVersion.class,()->spark.restoreCheckpointState(
            new JsonReader().parse("{\"version\":2,\"newField\":true}")));
        assertFalse(spark.unlocked());
    }

    @Test void cooldownAdvancesOnlyWithValidatedSimulationTime() {
        var spark=new InsurgenceSpark();spark.setUnlocked(true);spark.tryActivate();
        spark.advance(0);assertEquals(12,spark.cooldownRemaining());
        for(float invalid:new float[]{-1,Float.NaN,Float.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class,()->spark.advance(invalid));
        assertEquals(12,spark.cooldownRemaining());spark.advance(Float.MAX_VALUE);assertTrue(spark.ready());
    }
}
