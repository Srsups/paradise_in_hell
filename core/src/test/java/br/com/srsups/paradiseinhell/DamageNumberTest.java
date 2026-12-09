package br.com.srsups.paradiseinhell;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DamageNumberTest {
    @Test void labelsUseActualDamageAndTheWeaponThatProducedIt() {
        var number=DamageNumber.weapon(2.5f,1,2,WeaponType.BOW);
        assertEquals(CombatNumbers.format(2.5f),number.texto);assertEquals(WeaponType.BOW,number.weapon());
        assertThrows(IllegalArgumentException.class,()->DamageNumber.weapon(0,0,0,WeaponType.BOW));
    }
    @Test void reducedLabelsExpireEarlierAndHiddenModeKeepsTheModelUntouched() {
        var number=DamageNumber.weapon(5,0,0,WeaponType.SWORD);
        assertFalse(number.visible(HudSettings.DamageNumbers.HIDDEN));
        assertTrue(number.visible(HudSettings.DamageNumbers.NORMAL));
        number.update(.45f);
        assertFalse(number.visible(HudSettings.DamageNumbers.REDUCED));
        assertTrue(number.visible(HudSettings.DamageNumbers.NORMAL));
        number.update(.3f);assertTrue(number.deveSerRemovido());
    }
    @Test void aCleaveCannotLeaveAnUnboundedListOfNumbers() {
        var numbers=new ArrayList<DamageNumber>();
        for(int index=0;index<1000;index++)DamageNumber.add(numbers,DamageNumber.weapon(1,index,0,WeaponType.SCYTHE));
        assertEquals(DamageNumber.LIMIT,numbers.size());assertEquals(999,numbers.getLast().x);
    }
}
