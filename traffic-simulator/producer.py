from __future__ import annotations

import argparse
import time

import requests

from loader import chunk, load_csv


def main() -> None:
    parser = argparse.ArgumentParser(description="Push replay data to traffic backend")
    parser.add_argument("--file", required=True, help="CSV file path")
    parser.add_argument(
        "--mode",
        default="traffic-flow",
        choices=["traffic-flow", "vehicle-gps"],
        help="Select the backend endpoint payload shape",
    )
    parser.add_argument("--url", help="Override backend API URL")
    parser.add_argument("--batch-size", type=int, default=1, help="Records per request")
    parser.add_argument("--interval", type=float, default=0.5, help="Delay between requests in seconds")
    args = parser.parse_args()

    url = args.url or (
        "http://127.0.0.1:8080/api/data/traffic-flow"
        if args.mode == "traffic-flow"
        else "http://127.0.0.1:8080/api/data/vehicle-gps"
    )
    records = load_csv(args.file, args.mode)
    for batch in chunk(records, args.batch_size):
        payload = batch[0] if len(batch) == 1 else batch
        response = requests.post(url, json=payload, timeout=10)
        response.raise_for_status()
        print(f"sent {len(batch)} record(s)")
        time.sleep(args.interval)


if __name__ == "__main__":
    main()
