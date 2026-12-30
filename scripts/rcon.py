"""Minimal Source RCON client used by the local dedicated-server smoke test.

Usage: python scripts/rcon.py "command" ["command" ...]
Environment overrides: RCON_HOST, RCON_PORT, RCON_PASSWORD.
"""
import os
import socket
import struct
import sys
import time


def recv_exact(sock, length):
    data = b""
    while len(data) < length:
        chunk = sock.recv(length - len(data))
        if not chunk:
            raise EOFError("RCON connection closed")
        data += chunk
    return data


def packet(request_id, kind, payload):
    body = payload.encode("utf-8") + b"\x00\x00"
    data = struct.pack("<ii", request_id, kind) + body
    return struct.pack("<i", len(data)) + data


def read_packet(sock):
    (length,) = struct.unpack("<i", recv_exact(sock, 4))
    data = recv_exact(sock, length)
    request_id, kind = struct.unpack("<ii", data[:8])
    return request_id, kind, data[8:-2].decode("utf-8", "replace")


def main():
    host = os.environ.get("RCON_HOST", "127.0.0.1")
    port = int(os.environ.get("RCON_PORT", "25575"))
    password = os.environ.get("RCON_PASSWORD", "veinmining")
    with socket.create_connection((host, port), timeout=15) as sock:
        sock.sendall(packet(1, 3, password))
        request_id, _, _ = read_packet(sock)
        if request_id == -1:
            raise SystemExit("RCON authentication failed")
        next_id = 2
        for command in sys.argv[1:]:
            sock.sendall(packet(next_id, 2, command))
            sock.settimeout(15)
            parts = []
            while True:
                try:
                    _, _, text = read_packet(sock)
                    parts.append(text)
                except (socket.timeout, EOFError):
                    break
                if not text.strip():
                    break
                # Multi-packet replies are rare; a short quiet period collects them without
                # waiting 15 seconds after every single-packet command.
                sock.settimeout(0.25)
            print(f"> {command}\n{''.join(parts).rstrip()}\n")
            next_id += 1
            if command.strip().lower() in ("stop", "end"):
                break


if __name__ == "__main__":
    main()
