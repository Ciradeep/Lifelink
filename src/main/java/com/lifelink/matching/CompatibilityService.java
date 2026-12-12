package com.lifelink.matching;

import com.lifelink.common.BloodGroup;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.lifelink.common.BloodGroup.A_NEGATIVE;
import static com.lifelink.common.BloodGroup.A_POSITIVE;
import static com.lifelink.common.BloodGroup.AB_NEGATIVE;
import static com.lifelink.common.BloodGroup.AB_POSITIVE;
import static com.lifelink.common.BloodGroup.B_NEGATIVE;
import static com.lifelink.common.BloodGroup.B_POSITIVE;
import static com.lifelink.common.BloodGroup.O_NEGATIVE;
import static com.lifelink.common.BloodGroup.O_POSITIVE;

/** Red-cell compatibility: which donor groups can give to a given recipient group. */
@Service
public class CompatibilityService {

    private static final Map<BloodGroup, Set<BloodGroup>> COMPATIBLE_DONORS = new EnumMap<>(BloodGroup.class);

    static {
        COMPATIBLE_DONORS.put(O_NEGATIVE, EnumSet.of(O_NEGATIVE));
        COMPATIBLE_DONORS.put(O_POSITIVE, EnumSet.of(O_NEGATIVE, O_POSITIVE));
        COMPATIBLE_DONORS.put(A_NEGATIVE, EnumSet.of(O_NEGATIVE, A_NEGATIVE));
        COMPATIBLE_DONORS.put(A_POSITIVE, EnumSet.of(O_NEGATIVE, O_POSITIVE, A_NEGATIVE, A_POSITIVE));
        COMPATIBLE_DONORS.put(B_NEGATIVE, EnumSet.of(O_NEGATIVE, B_NEGATIVE));
        COMPATIBLE_DONORS.put(B_POSITIVE, EnumSet.of(O_NEGATIVE, O_POSITIVE, B_NEGATIVE, B_POSITIVE));
        COMPATIBLE_DONORS.put(AB_NEGATIVE, EnumSet.of(O_NEGATIVE, A_NEGATIVE, B_NEGATIVE, AB_NEGATIVE));
        COMPATIBLE_DONORS.put(AB_POSITIVE, EnumSet.allOf(BloodGroup.class));
    }

    /** Donor blood groups that can safely give to a recipient of {@code recipientGroup}. */
    public Set<BloodGroup> compatibleDonorGroups(BloodGroup recipientGroup) {
        return COMPATIBLE_DONORS.get(recipientGroup);
    }

    public boolean isCompatible(BloodGroup donorGroup, BloodGroup recipientGroup) {
        return compatibleDonorGroups(recipientGroup).contains(donorGroup);
    }
}
