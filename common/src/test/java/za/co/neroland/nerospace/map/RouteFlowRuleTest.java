package za.co.neroland.nerospace.map;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.map.MapFlow;
import za.co.neroland.nerospace.api.route.FlightState;

/** 2.12.0: how a cargo route reads on a map. */
class RouteFlowRuleTest {

    @Test
    void holdingStallsUnderWayFlowsOtherwiseIdle() {
        assertEquals(MapFlow.IDLE, RouteFlowRule.of(List.of()));
        assertEquals(MapFlow.IDLE, RouteFlowRule.of(List.of(FlightState.DELIVERED, FlightState.DROPPED)));
        assertEquals(MapFlow.FLOWING, RouteFlowRule.of(List.of(FlightState.IN_FLIGHT)));
        assertEquals(MapFlow.FLOWING, RouteFlowRule.of(List.of(FlightState.AWAITING_CHUNK)));
        assertEquals(MapFlow.FLOWING, RouteFlowRule.of(List.of(FlightState.UNLOADING, FlightState.DELIVERED)));
        assertEquals(MapFlow.STALLED, RouteFlowRule.of(List.of(FlightState.IN_FLIGHT, FlightState.HOLDING)));
    }
}
