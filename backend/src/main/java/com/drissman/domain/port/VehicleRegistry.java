package com.drissman.domain.port;

import com.drissman.domain.entity.Vehicle;

/** Registre externe des véhicules et de leurs positions (Kernel resources). Best-effort, en arrière-plan. */
public interface VehicleRegistry {

    void registerInBackground(Vehicle vehicle);

    void pushPositionInBackground(Vehicle vehicle);
}
