#!/usr/bin/env python3
"""极简 Minecraft 1.20.1 (protocol 763) 客户端:
- SLP 状态查询(服务器列表数据)
- 离线模式登录加入(无加密;压缩已用 network-compression-threshold=-1 关闭,
  但仍兼容处理 Set Compression)
用途: 复现 KERONGPenguin 未绑定新玩家被踢后在服务器列表中的幽灵在线问题。
"""
import json
import socket
import struct
import time
import zlib

PROTOCOL = 763  # 1.20.1

# ---------- 基础编解码 ----------

def write_varint(n: int) -> bytes:
    out = b""
    while True:
        b = n & 0x7F
        n >>= 7
        if n:
            out += bytes([b | 0x80])
        else:
            out += bytes([b])
            return out

def write_string(s: str) -> bytes:
    raw = s.encode("utf-8")
    return write_varint(len(raw)) + raw


class Reader:
    def __init__(self, data: bytes):
        self.buf = data
        self.pos = 0

    def varint(self) -> int:
        num = 0
        for i in range(5):
            if self.pos >= len(self.buf):
                raise EOFError("varint eof")
            b = self.buf[self.pos]
            self.pos += 1
            num |= (b & 0x7F) << (7 * i)
            if not (b & 0x80):
                break
        return num

    def string(self) -> str:
        n = self.varint()
        raw = self.buf[self.pos:self.pos + n]
        self.pos += n
        return raw.decode("utf-8", "replace")

    def rest(self) -> bytes:
        out = self.buf[self.pos:]
        self.pos = len(self.buf)
        return out

    def uuid_bytes(self) -> bytes:
        raw = self.buf[self.pos:self.pos + 16]
        self.pos += 16
        return raw


class Conn:
    """带封包分帧的连接(未压缩模式 + 可选 zlib)。"""

    def __init__(self, host: str, port: int, timeout: float = 10.0):
        self.sock = socket.create_connection((host, port), timeout=timeout)
        self.sock.settimeout(timeout)
        self.buf = b""
        self.threshold = -1  # 压缩阈值;-1 未启用

    def close(self):
        try:
            self.sock.close()
        except OSError:
            pass

    def _recv_more(self):
        chunk = self.sock.recv(65536)
        if not chunk:
            raise EOFError("socket closed")
        self.buf += chunk

    def _read_varint_stream(self) -> int:
        num = 0
        for i in range(5):
            while self.pos >= len(self.buf):
                self._recv_more()
            b = self.buf[self.pos]
            self.pos += 1
            num |= (b & 0x7F) << (7 * i)
            if not (b & 0x80):
                break
        return num

    # 读取一个完整封包,返回 (packet_id, payload)
    def read_packet(self) -> tuple:
        while True:
            self.pos = 0
            try:
                length = self._read_varint_stream()
                while len(self.buf) - self.pos < length:
                    self._recv_more()
                frame = self.buf[self.pos:self.pos + length]
                self.buf = self.buf[self.pos + length:]
                break
            except EOFError:
                raise
        r = Reader(frame)
        if self.threshold >= 0:
            data_len = r.varint()
            if data_len > 0:
                payload = zlib.decompress(r.rest())
            else:
                payload = r.rest()
            rr = Reader(payload)
            pid = rr.varint()
            return pid, payload[rr.pos:]
        pid = r.varint()
        return pid, frame[r.pos:]

    def send_packet(self, packet_id: int, payload: bytes = b""):
        body = write_varint(packet_id) + payload
        if self.threshold >= 0 and len(body) >= self.threshold:
            comp = zlib.compress(body)
            payload2 = write_varint(len(body)) + comp
            frame = write_varint(len(payload2)) + payload2
        else:
            frame = write_varint(len(body)) + body
        self.sock.sendall(frame)

    def set_threshold(self, t: int):
        self.threshold = t


def handshake(conn: Conn, host: str, port: int, next_state: int):
    payload = write_varint(PROTOCOL) + write_string(host) + struct.pack(">H", port) + write_varint(next_state)
    conn.send_packet(0x00, payload)


def slp_query(host: str, port: int, timeout: float = 8.0) -> dict:
    """服务器列表(Status)查询,返回 JSON dict。"""
    c = Conn(host, port, timeout)
    try:
        handshake(c, host, port, 1)
        c.send_packet(0x00)
        deadline = time.time() + timeout
        c.sock.settimeout(timeout)
        while time.time() < deadline:
            pid, payload = c.read_packet()
            if pid == 0x00:
                r = Reader(payload)
                return json.loads(r.string())
        return {}
    finally:
        c.close()


def login_join(host: str, port: int, name: str, timeout: float = 20.0) -> dict:
    """离线模式登录并保持在 play 状态直到被断开。
    返回 dict: login_ok, disconnect_packet(bool), disconnect_text,
    joined_play(bool: 是否进入 play 状态), all_bytes(收到的原始字节, 用于关键词扫描)
    """
    result = {"login_ok": False, "joined_play": False, "disconnect_packet": False,
              "disconnect_text": "", "raw_tail": b""}
    c = Conn(host, port, timeout)
    try:
        handshake(c, host, port, 2)
        # Login Start (0x00): username + optional UUID(不存在=0x00 一字节)
        c.send_packet(0x00, write_string(name) + b"\x00")
        state = "login"
        raw = b""
        deadline = time.time() + timeout
        while time.time() < deadline:
            try:
                pid, payload = c.read_packet()
            except EOFError:
                break
            except (socket.timeout, OSError):
                break
            raw += bytes([pid]) if pid < 128 else b""
            raw += payload[:200]
            if state == "login":
                if pid == 0x03:  # Set Compression
                    r = Reader(payload)
                    c.set_threshold(r.varint())
                elif pid == 0x02:  # Login Success
                    result["login_ok"] = True
                    state = "play"
                elif pid == 0x00:  # Login Disconnect(拒入)
                    r = Reader(payload)
                    result["disconnect_packet"] = True
                    result["disconnect_text"] = r.string()
                    break
            else:  # play
                result["joined_play"] = True
                if pid == 0x1A:  # kick_disconnect (play Disconnect)
                    r = Reader(payload)
                    result["disconnect_packet"] = True
                    result["disconnect_text"] = r.string()
        result["raw_tail"] = raw[-4000:]
        return result
    finally:
        c.close()


if __name__ == "__main__":
    import sys
    mode = sys.argv[1] if len(sys.argv) > 1 else "slp"
    host = sys.argv[2] if len(sys.argv) > 2 else "127.0.0.1"
    port = int(sys.argv[3]) if len(sys.argv) > 3 else 25565
    if mode == "slp":
        print(json.dumps(slp_query(host, port), ensure_ascii=False, indent=1))
    elif mode == "join":
        name = sys.argv[4] if len(sys.argv) > 4 else "TestGhost"
        print(json.dumps(login_join(host, port, name), ensure_ascii=False, indent=1))
