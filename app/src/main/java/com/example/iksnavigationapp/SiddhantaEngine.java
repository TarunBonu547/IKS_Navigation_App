package com.example.iksnavigationapp;

/**
 * SiddhantaEngine provides calculations based on Indian Knowledge Systems (IKS) principles.
 * For this demo, it calculates the offset required to align Magnetic North to True North
 * (Siddhanta-aligned orientation) for Hyderabad in April.
 */
public class SiddhantaEngine {

    /**
     * Returns the True North offset in degrees.
     * In a full implementation, this would use the Equation of Time, 
     * Solar Declination, and local longitude.
     * 
     * For Hyderabad (approx 78.48 E) in April, the magnetic declination 
     * is roughly +1.5 degrees, but IKS "True North" (Dharma-aligned) 
     * may include an Equation of Time correction.
     * 
     * @return offset in degrees to be added to the magnetic heading.
     */
    public static float getTrueNorthOffset() {
        // Hardcoded demo value for Hyderabad in April.
        // This combines Magnetic Declination (~1.5) and 
        // a simplified Equation of Time correction.
        return 1.85f; 
    }
}
