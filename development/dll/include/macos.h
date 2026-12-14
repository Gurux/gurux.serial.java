// Copyright (c) Gurux Ltd. Licensed under GPL-2.0-only.
// Included only by the Darwin implementation of gurux.serial.cpp.
#pragma once

#include <chrono>
#include <map>
#include <memory>
#include <mutex>
#include <poll.h>

namespace {
void GetMacSerialPorts(JNIEnv* env, vector<string>& ports)
{
    DIR* devices = opendir("/dev");
    if (!devices)
    {
        ReportError(env, "Cannot enumerate /dev.");
        return;
    }
    // Use callout devices. The tty.* aliases can wait for carrier detect.
    while (dirent* entry = readdir(devices))
    {
        if (strncmp(entry->d_name, "cu.", 3) == 0)
            ports.emplace_back(string("/dev/") + entry->d_name);
    }
    closedir(devices);
}

// Retain the descriptor until outstanding operations have observed cancellation.
// Closing the pipe writer wakes every poller without reusing the port number.
struct MacPort
{
    int fd = -1;
    int cancel[2] = {-1, -1};
    bool sendingBreak = false;

    ~MacPort()
    {
        if (fd >= 0) close(fd);
        if (cancel[0] >= 0) close(cancel[0]);
        if (cancel[1] >= 0) close(cancel[1]);
    }
};

mutex portsLock;
map<int, shared_ptr<MacPort>> openPorts;

shared_ptr<MacPort> findPort(int fd)
{
    lock_guard<mutex> lock(portsLock);
    auto it = openPorts.find(fd);
    return it == openPorts.end() ? nullptr : it->second;
}

jint openMacPort(JNIEnv* env, jstring name)
{
    auto port = make_shared<MacPort>();
    const char* path = env->GetStringUTFChars(name, nullptr);
    if (!path) return 0;
    int fd = open(path, O_RDWR | O_NOCTTY | O_NONBLOCK | O_CLOEXEC);
    env->ReleaseStringUTFChars(name, path);
    if (fd == 0)
    {
        // Java reserves zero for a closed port.
        fd = fcntl(0, F_DUPFD_CLOEXEC, 3);
        close(0);
    }
    port->fd = fd;
    termios options = {};
    if (fd < 0 || tcgetattr(fd, &options) || ioctl(fd, TIOCEXCL, 0) || pipe(port->cancel))
    {
        ReportError(env, "Cannot open macOS serial port.");
        return 0;
    }
    fcntl(port->cancel[0], F_SETFD, FD_CLOEXEC);
    fcntl(port->cancel[1], F_SETFD, FD_CLOEXEC);
    cfmakeraw(&options);
    options.c_cflag = CS8 | CREAD | CLOCAL;
    options.c_cc[VMIN] = 1;
    options.c_cc[VTIME] = 0;
    if (cfsetspeed(&options, B9600) || tcsetattr(fd, TCSAFLUSH, &options))
    {
        ReportError(env, "Cannot configure macOS serial port.");
        return 0;
    }
    lock_guard<mutex> lock(portsLock);
    openPorts.emplace(fd, port);
    return fd;
}

void closeMacPort(int fd)
{
    lock_guard<mutex> lock(portsLock);
    auto it = openPorts.find(fd);
    if (it == openPorts.end()) return;
    close(it->second->cancel[1]);
    it->second->cancel[1] = -1;
    openPorts.erase(it);
}

// A nonpositive timeout means wait until data arrives or the port closes.
int transferMac(JNIEnv* env, int fd, jbyte* bytes, int size, int timeout, bool writing)
{
    auto port = findPort(fd);
    if (!port)
    {
        if (writing) ReportError(env, "Serial port closed.");
        return 0;
    }
    using namespace chrono;
    auto deadline = steady_clock::now() + milliseconds(timeout);
    pollfd fds[] = {{fd, static_cast<short>(writing ? POLLOUT : POLLIN), 0},
                    {port->cancel[0], POLLIN, 0}};
    int offset = 0;
    while (offset < size)
    {
        int wait = -1;
        if (timeout > 0)
        {
            auto remaining = ceil<milliseconds>(deadline - steady_clock::now()).count();
            if (remaining <= 0)
            {
                if (writing) ReportError(env, "Serial write timed out.");
                return 0;
            }
            wait = static_cast<int>(remaining);
        }
        int ready = poll(fds, 2, wait);
        if (ready < 0 && errno == EINTR) continue;
        if (!ready || fds[1].revents)
        {
            if (writing) ReportError(env, ready ? "Serial port closed." : "Serial write timed out.");
            return 0;
        }
        if (ready < 0 || !(fds[0].revents & fds[0].events))
        {
            ReportError(env, "Serial port disconnected.");
            return 0;
        }
        ssize_t count = writing ? write(fd, bytes + offset, size - offset) : read(fd, bytes, size);
        if (count < 0 && (errno == EAGAIN || errno == EINTR)) continue;
        if (count <= 0)
        {
            ReportError(env, "Serial I/O failed.");
            return 0;
        }
        offset += count;
        if (!writing) break;
    }
    return offset;
}
}

extern "C" JNIEXPORT jboolean JNICALL
Java_gurux_io_NativeCode_getBreakState(JNIEnv* env, jclass, jlong fd)
{
    lock_guard<mutex> lock(portsLock);
    auto it = openPorts.find(fd);
    if (it == openPorts.end())
    {
        ReportError(env, "Serial port closed.");
        return JNI_FALSE;
    }
    return it->second->sendingBreak;
}
