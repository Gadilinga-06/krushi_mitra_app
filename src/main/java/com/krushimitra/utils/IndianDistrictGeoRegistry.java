package com.krushimitra.utils;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reference coordinates for Karnataka districts and major Indian agricultural regions
 * used when browser GPS is unavailable or manual district selection is chosen.
 */
public final class IndianDistrictGeoRegistry {

	public record DistrictCoord(String state, String district, BigDecimal latitude, BigDecimal longitude) {
	}

	private static final Map<String, DistrictCoord> REGISTRY = new LinkedHashMap<>();

	static {
		register("Karnataka", "Bengaluru Rural", "13.2846", "77.6078");
		register("Karnataka", "Mandya", "12.5218", "76.8951");
		register("Karnataka", "Mysuru", "12.2958", "76.6394");
		register("Karnataka", "Hassan", "13.0033", "76.1004");
		register("Karnataka", "Tumakuru", "13.3379", "77.1173");
		register("Karnataka", "Belagavi", "15.8497", "74.4977");
		register("Karnataka", "Dharwad", "15.4589", "75.0078");
		register("Karnataka", "Kalaburagi", "17.3297", "76.8343");
		register("Karnataka", "Raichur", "16.2120", "77.3439");
		register("Karnataka", "Shivamogga", "13.9299", "75.5681");
		register("Karnataka", "Davanagere", "14.4644", "75.9218");
		register("Karnataka", "Ballari", "15.1394", "76.9214");
		register("Karnataka", "Vijayapura", "16.8302", "75.7100");
		register("Karnataka", "Chikkamagaluru", "13.3161", "75.7720");
		register("Karnataka", "Kolar", "13.1362", "78.1291");
		register("Karnataka", "Haveri", "14.7951", "75.3991");
		register("Andhra Pradesh", "Guntur", "16.3067", "80.4365");
		register("Telangana", "Warangal", "17.9689", "79.5941");
		register("Tamil Nadu", "Thanjavur", "10.7870", "79.1378");
		register("Maharashtra", "Nashik", "19.9975", "73.7898");
		register("Kerala", "Palakkad", "10.7867", "76.6548");
	}

	private IndianDistrictGeoRegistry() {
	}

	private static void register(String state, String district, String lat, String lon) {
		REGISTRY.put(key(state, district), new DistrictCoord(state, district, new BigDecimal(lat), new BigDecimal(lon)));
	}

	public static DistrictCoord findOrDefault(String state, String district) {
		if (state != null && district != null) {
			DistrictCoord exact = REGISTRY.get(key(state, district));
			if (exact != null) {
				return exact;
			}
		}
		if (district != null) {
			for (DistrictCoord coord : REGISTRY.values()) {
				if (coord.district().equalsIgnoreCase(district.trim())) {
					return coord;
				}
			}
		}
		return REGISTRY.get(key("Karnataka", "Mandya"));
	}

	public static List<DistrictCoord> allSupportedDistricts() {
		return List.copyOf(REGISTRY.values());
	}

	private static String key(String state, String district) {
		return state.trim().toLowerCase() + "|" + district.trim().toLowerCase();
	}
}
