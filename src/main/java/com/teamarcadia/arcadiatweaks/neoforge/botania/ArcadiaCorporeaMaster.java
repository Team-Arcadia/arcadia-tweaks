package com.teamarcadia.arcadiatweaks.neoforge.botania;

import velrondevs.botania.api.corporea.CorporeaSpark;

import java.util.Set;

/**
 * A Corporea spark that remembers when it last walked its network.
 *
 * @author vyrriox
 */
public interface ArcadiaCorporeaMaster {

    void arcadia$walked(Set<CorporeaSpark> network);

    /** True when walking again at once would find the same sparks in the same order. */
    boolean arcadia$walkStillHolds();
}
