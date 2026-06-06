package mygoodworld.com;

import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapLayers;

import java.util.ArrayList;

public class LayerSetup {

	public static int[][] computeBackgroundForeground(MapLayers allLayers) {
		ArrayList<Integer> bgIndices = new ArrayList<>();
		ArrayList<Integer> fgIndices = new ArrayList<>();
		String[] foregroundLayerNames = {
			"ob", "life", "life roof", "par shipr", "shipalem", "roof", "castle roof", "castle", "castel",
			"cherkov" , "par"
		};
		for (int i = 0; i < allLayers.getCount(); i++) {
			MapLayer layer = allLayers.get(i);
			String layerName = layer.getName().toLowerCase();
			boolean isForeground = false;
			for (String fgName : foregroundLayerNames) {
				if (layerName.equals(fgName.toLowerCase())) {
					fgIndices.add(i);
					isForeground = true;
					break;
				}
			}
			if (!isForeground && !layerName.equals("collision") && !layerName.startsWith("tp") && !layerName.equals("spawn")) {
				bgIndices.add(i);
			}
		}
		int[] bg = new int[bgIndices.size()];
		for (int i = 0; i < bgIndices.size(); i++) bg[i] = bgIndices.get(i);
		int[] fg = new int[fgIndices.size()];
		for (int i = 0; i < fgIndices.size(); i++) fg[i] = fgIndices.get(i);
		return new int[][] { bg, fg };
	}
}


