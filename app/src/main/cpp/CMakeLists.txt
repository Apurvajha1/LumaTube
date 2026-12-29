cmake_minimum_required(VERSION 3.22.1)
project(luma-dsp LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

add_library(luma-dsp SHARED
    luma_dsp.cpp
    jni_bridge.cpp
)

target_compile_options(luma-dsp PRIVATE
    -O3
    -Wall
    -Wextra
    -Wno-unused-parameter
)

find_library(log-lib log)

target_link_libraries(luma-dsp
    ${log-lib}
)
