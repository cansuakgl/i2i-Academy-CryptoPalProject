package com.nomisma.demo.assets.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Recent historical trend points for a single asset.")
public record AssetTrendResponse(
	String assetSymbol,
	int pointCount,
	List<AssetTrendPointResponse> points
) {
}
