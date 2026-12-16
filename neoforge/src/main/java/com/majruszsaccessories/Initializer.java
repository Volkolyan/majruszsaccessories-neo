package com.majruszsaccessories;

import com.majruszlibrary.modhelper.DataNeoForge;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod( MajruszsAccessories.MOD_ID )
public class Initializer {
    public Initializer( IEventBus modEventBus ) {
        DataNeoForge.EVENT_BUSES.put( MajruszsAccessories.MOD_ID, modEventBus );
        MajruszsAccessories.HELPER.register();
    }
}
