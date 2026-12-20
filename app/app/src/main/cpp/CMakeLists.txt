
cmake_minimum_required(VERSION 3.22.1)

project("krusho")

add_library(
    krusho
    SHARED
    native-lib.cpp
)

find_library(
    log-lib
    log
)

target_link_libraries(
    krusho
    ${log-lib}
)
