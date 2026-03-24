from __future__ import annotations

from pathlib import Path
from typing import Iterable

import pandas as pd


def load_csv(path: str | Path, mode: str) -> list[dict]:
    dataframe = pd.read_csv(path)
    records: list[dict] = []
    for row in dataframe.to_dict(orient="records"):
        if mode == "traffic-flow":
            records.append(
                {
                    "intersectionId": row.get("intersection_id") or row.get("intersectionId"),
                    "direction": row.get("direction", "NORTH"),
                    "volume": row.get("volume", 0),
                    "speed": row.get("speed", 0),
                    "occupancy": row.get("occupancy", 0),
                    "timestamp": row.get("timestamp"),
                }
            )
        else:
            records.append(
                {
                "vehicleId": row.get("vehicle_id") or row.get("vehicleId"),
                "lng": row.get("lng") or row.get("longitude"),
                "lat": row.get("lat") or row.get("latitude"),
                "speed": row.get("speed", 0),
                "heading": row.get("heading", 0),
                "timestamp": row.get("timestamp"),
            }
            )
    return records


def chunk(records: Iterable[dict], size: int) -> list[list[dict]]:
    batch: list[dict] = []
    batches: list[list[dict]] = []
    for item in records:
        batch.append(item)
        if len(batch) >= size:
            batches.append(batch)
            batch = []
    if batch:
        batches.append(batch)
    return batches
