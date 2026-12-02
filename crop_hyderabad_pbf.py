import osmium
import sys


MIN_LON, MIN_LAT = 78.30, 17.25
MAX_LON, MAX_LAT = 78.60, 17.55


class WayCollector(osmium.SimpleHandler):
    def __init__(self):
        super().__init__()
        self.way_node_ids = set()
        self.way_count = 0

    def way(self, w):
        if w.tags.get("highway") is None:
            return
        if any(MIN_LON <= member.location.lon <= MAX_LON
               and MIN_LAT <= member.location.lat <= MAX_LAT
               for member in w.nodes
               if member.location.valid()):
            self.way_count += 1
            for member in w.nodes:
                self.way_node_ids.add(member.ref)


class HyderabadHandler(osmium.SimpleHandler):
    def __init__(self, writer):
        super().__init__()
        self.writer = writer
        self.way_node_ids = set()
        self.node_count = 0
        self.way_count = 0

    def node(self, n):
        if (n.location.valid()
                and (MIN_LON <= n.location.lon <= MAX_LON
                     and MIN_LAT <= n.location.lat <= MAX_LAT
                     or n.id in self.way_node_ids)):
            self.writer.add_node(n)
            self.node_count += 1

    def way(self, w):
        if (w.tags.get("highway") is not None
                and any(MIN_LON <= member.location.lon <= MAX_LON
               and MIN_LAT <= member.location.lat <= MAX_LAT
               for member in w.nodes
               if member.location.valid())):
            self.writer.add_way(w)
            self.way_count += 1


def main():
    if len(sys.argv) != 3:
        raise SystemExit("Usage: crop_hyderabad_pbf.py <input.pbf> <output.pbf>")

    input_path, output_path = sys.argv[1], sys.argv[2]
    print("Pass 1: identifying ways intersecting central Hyderabad", flush=True)
    index = osmium.index.create_map("sparse_mem_array")
    locations = osmium.NodeLocationsForWays(index)
    locations.ignore_errors()
    locations.apply_nodes_to_ways = True
    collector = WayCollector()
    reader = osmium.io.Reader(input_path)
    osmium.apply(reader, locations, collector)
    reader.close()
    print(f"Selected {collector.way_count} ways and {len(collector.way_node_ids)} referenced nodes", flush=True)

    writer = osmium.SimpleWriter(output_path, overwrite=True)
    handler = HyderabadHandler(writer)
    handler.way_node_ids = collector.way_node_ids
    index = osmium.index.create_map("sparse_mem_array")
    locations = osmium.NodeLocationsForWays(index)
    locations.ignore_errors()
    locations.apply_nodes_to_ways = True
    reader = osmium.io.Reader(input_path)
    osmium.apply(reader, locations, handler)
    reader.close()
    writer.close()
    print(f"Wrote {handler.node_count} nodes and {handler.way_count} ways to {output_path}", flush=True)


if __name__ == "__main__":
    main()
