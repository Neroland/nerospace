package za.co.neroland.nerospace.map;

import java.util.Collection;

import za.co.neroland.nerolandcore.map.MapFlow;
import za.co.neroland.nerospace.api.route.FlightState;

/**
 * How a cargo route reads on a map (2.12.0), pure: from the states of the route's flights that are not finished.
 * <ul>
 *   <li>{@link MapFlow#STALLED} while any of them is {@link FlightState#HOLDING} (the destination cannot take the
 *       rocket: no pad, a rocket already docked, or the pad refused the cargo).</li>
 *   <li>{@link MapFlow#FLOWING} while any other flight is under way (in flight, waiting for the destination to
 *       load, unloading).</li>
 *   <li>{@link MapFlow#IDLE} otherwise: the route waits for its next launch.</li>
 * </ul>
 * A pad's own fuel buffer is not read: it lives in the pad's block entity, not in the route registry.
 */
public final class RouteFlowRule {

    private RouteFlowRule() {
    }

    public static MapFlow of(Collection<FlightState> liveFlights) {
        boolean moving = false;
        for (FlightState state : liveFlights) {
            if (state == null || state.isTerminal()) {
                continue;
            }
            if (state == FlightState.HOLDING) {
                return MapFlow.STALLED;
            }
            moving = true;
        }
        return moving ? MapFlow.FLOWING : MapFlow.IDLE;
    }
}
