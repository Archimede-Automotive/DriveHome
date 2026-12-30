package com.archimede.vehicle.ipc;
import android.os.Bundle;
interface IDoorStatus {
    Bundle readSnapshot(int protocolVersion);
}
