# Keep Telegram's pinned tgcalls checkout clean. Each ABI gets its own copies.
find_package(Git REQUIRED)
set(calls_patch "${CMAKE_CURRENT_LIST_DIR}/../../../patches/tgcalls/0001-custom-audio-bitrate.patch")
set_property(DIRECTORY APPEND PROPERTY CMAKE_CONFIGURE_DEPENDS "${calls_patch}")
set(calls_work "${CMAKE_CURRENT_BINARY_DIR}/nagramv_calls")
foreach(impl IN ITEMS GroupInstanceCustomImpl GroupInstanceReferenceImpl)
    set(source "tgcalls/group/${impl}.cpp")
    set(original "tgcalls/${source}")
    if(NOT original IN_LIST TGCALLS_SOURCES)
        message(FATAL_ERROR "Review the Nagram V bitrate patch for ${original}")
    endif()
    configure_file("${original}" "${calls_work}/${source}" COPYONLY)
    list(REMOVE_ITEM TGCALLS_SOURCES "${original}")
    list(APPEND TGCALLS_SOURCES "${calls_work}/${source}")
    set_source_files_properties("${calls_work}/${source}" PROPERTIES
        INCLUDE_DIRECTORIES "${CMAKE_CURRENT_SOURCE_DIR}/tgcalls/tgcalls/group")
endforeach()
execute_process(
    COMMAND "${CMAKE_COMMAND}" -E env "GIT_CEILING_DIRECTORIES=${CMAKE_CURRENT_BINARY_DIR}"
        "${GIT_EXECUTABLE}" apply --no-index --whitespace=nowarn "${calls_patch}"
    WORKING_DIRECTORY "${calls_work}"
    RESULT_VARIABLE calls_patch_status)
if(NOT calls_patch_status EQUAL 0)
    message(FATAL_ERROR "Failed to apply ${calls_patch} to tgcalls")
endif()
